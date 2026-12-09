package com.eyadmkv.nagham.playback

import android.content.Intent
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.eyadmkv.nagham.NaghamApp

/**
 * One ExoPlayer and one MediaSession, owned by the service so playback survives the UI
 * (ARCHITECTURE.md). Media3 handles audio focus and becoming-noisy for us.
 */
// Media3 marks parts of its player API as unstable and wants the opt-in stated where it is used.
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        // The data source factory only intercepts nagham-stream:// uris; local files still go
        // straight to the file system (StreamingDataSource).
        val player = ExoPlayer.Builder(this)
            .setMediaSourceFactory(
                DefaultMediaSourceFactory(StreamingDataSourceFactory(NaghamApp.instance.streaming)),
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
        // A failed stream either advances or stops, and which one is a decision with reasons
        // rather than a reflex: AutoSkip holds them.
        val autoSkip = AutoSkip()
        player.addListener(object : androidx.media3.common.Player.Listener {
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
                val decision = autoSkip.onFailure(
                    failure = com.eyadmkv.nagham.data.streaming.StreamFailure.Gone(error.message),
                    repeatOne = player.repeatMode == androidx.media3.common.Player.REPEAT_MODE_ONE,
                    playIntent = player.playWhenReady,
                    hasNext = player.hasNextMediaItem(),
                )
                if (decision == AutoSkip.Decision.Skip) {
                    player.seekToNextMediaItem()
                    player.prepare()
                    player.play()
                } else {
                    player.pause()
                }
            }

            override fun onEvents(player: androidx.media3.common.Player, events: androidx.media3.common.Player.Events) {
                autoSkip.onPosition(player.currentPosition, player.isPlaying)
            }
        })
        session = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = session?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }
}
