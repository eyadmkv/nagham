package com.eyadmkv.nagham.playback

import android.content.Intent
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.eyadmkv.nagham.NaghamApp
import com.eyadmkv.nagham.data.NerdStats
import com.eyadmkv.nagham.data.TelemetryProvenance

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
                val failure = failureFor(error)
                // The screen says why instead of sitting at 0:00, and the reason is cleared by the
                // next track that actually plays.
                PlaybackFailure.set(failure)
                val decision = autoSkip.onFailure(
                    failure = failure,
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

            override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
                PlaybackFailure.clear()
                // The measured figures describe one stream; the queue moving on drops them rather
                // than showing the last track's codec over this one.
                NerdStats.onTrackTransition(mediaItem?.mediaId)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == androidx.media3.common.Player.STATE_READY) PlaybackFailure.clear()
            }

            override fun onEvents(player: androidx.media3.common.Player, events: androidx.media3.common.Player.Events) {
                autoSkip.onPosition(player.currentPosition, player.isPlaying)
            }
        })
        // What the decoder is actually being fed, for "stats for nerds".
        //
        // Nothing else writes it: `NerdStats.current` had no writer at all, so the stats sheet the
        // player draws from it sat empty and the Lossless / Hi-Res labels had nothing to decide
        // on. The audio renderer is the only place the real format appears - what a source claimed
        // it would serve is recorded separately, by the resolver - so this is where it is read.
        player.addAnalyticsListener(object : androidx.media3.exoplayer.analytics.AnalyticsListener {
            override fun onAudioInputFormatChanged(
                eventTime: androidx.media3.exoplayer.analytics.AnalyticsListener.EventTime,
                format: androidx.media3.common.Format,
                decoderReuseEvaluation: androidx.media3.exoplayer.DecoderReuseEvaluation?,
            ) {
                // Read before anything below: a track change between these reads and the publish
                // would otherwise land the previous track's figures over the new one, which is
                // what the generation is for.
                val generation = NerdStats.currentGeneration
                val mediaId = player.currentMediaItem?.mediaId
                val rate = format.sampleRate.takeIf { it > 0 }
                val channels = format.channelCount.takeIf { it > 0 }
                val kbps = format.bitrate.takeIf { it > 0 }?.let { it / 1000 }
                val bitDepth = when (format.pcmEncoding) {
                    androidx.media3.common.C.ENCODING_PCM_8BIT -> 8
                    androidx.media3.common.C.ENCODING_PCM_16BIT -> 16
                    androidx.media3.common.C.ENCODING_PCM_24BIT -> 24
                    androidx.media3.common.C.ENCODING_PCM_32BIT,
                    androidx.media3.common.C.ENCODING_PCM_FLOAT,
                    -> 32
                    // Anything else is a container the renderer did not state a depth for, and an
                    // absent measurement is not a figure: the labels are decided without it.
                    else -> null
                }
                NerdStats.publish(
                    NerdStats.Snapshot(
                        mimeType = format.sampleMimeType,
                        bitrateKbps = kbps,
                        sampleRateHz = rate,
                        channels = channels,
                        bitDepth = bitDepth,
                        claimed = NerdStats.declaredFormat(mediaId),
                        sourceName = NerdStats.sourceFor(mediaId),
                        bitrateProvenance = if (kbps != null) {
                            TelemetryProvenance.MEASURED
                        } else {
                            TelemetryProvenance.UNKNOWN
                        },
                        // True PCM throughput, never the encoded rate: sampleRate * depth * channels.
                        pcmDataRateKbps = if (rate != null && bitDepth != null && channels != null) {
                            (rate.toLong() * bitDepth * channels / 1000L).toInt()
                        } else {
                            null
                        },
                        mediaId = mediaId,
                    ),
                    expectedGeneration = generation,
                )
            }
        })
        session = MediaSession.Builder(this, player).build()
    }

    /**
     * What kind of failure the player hit, told apart instead of all being called a dead track.
     *
     * A track that will not resolve throws [com.eyadmkv.nagham.data.streaming.StreamFailure] and
     * the data source carries it here as the cause; when the player failed below that, its own
     * error code still separates "the network is gone" from "this file is not there". Calling an
     * offline phone a dead track is what used to walk the queue to its end.
     */
    private fun failureFor(error: androidx.media3.common.PlaybackException): com.eyadmkv.nagham.data.streaming.StreamFailure {
        var cause: Throwable? = error
        var depth = 0
        while (cause != null && depth < 8) {
            // The SABR data source wraps the reason in its own IOException and does not always
            // keep it as the cause, so the field is the reliable place to read it from.
            (cause as? SabrPlaybackException)?.let { return it.failure }
            (cause as? com.eyadmkv.nagham.data.streaming.StreamFailure)?.let { return it }
            cause = cause.cause
            depth++
        }
        return when (error.errorCode) {
            androidx.media3.common.PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
            androidx.media3.common.PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            -> com.eyadmkv.nagham.data.streaming.StreamFailure.Offline(error)

            androidx.media3.common.PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND ->
                com.eyadmkv.nagham.data.streaming.StreamFailure.Gone(error.message)

            else -> com.eyadmkv.nagham.data.streaming.StreamFailure.RequestFailed(error.message, error)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {
        val player = session?.player
        if (player == null || !player.playWhenReady || player.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        // Everything measured describes the player being destroyed here, and the process outlives
        // it: a service standing back up would otherwise inherit the last session's figures.
        NerdStats.forgetLastSession()
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }
}
