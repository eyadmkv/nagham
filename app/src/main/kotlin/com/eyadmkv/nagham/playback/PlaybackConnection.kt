package com.eyadmkv.nagham.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.eyadmkv.nagham.data.model.Track
import com.eyadmkv.nagham.data.streaming.RemoteSong
import com.eyadmkv.nagham.data.streaming.StreamingRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlayerUiState(
    val connected: Boolean = false,
    val isPlaying: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val artUri: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    val shuffle: Boolean = false,
    val repeat: Int = 0,
) {
    val progress: Float
        get() = if (durationMs <= 0L) 0f else (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
}

class PlaybackConnection(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controller: MediaController? = null
    private var ticker: Job? = null

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) = publish()
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            // "End of album": pause as soon as the queue moves to a different album.
            val album = sleepAlbum
            if (album != null && mediaItem != null && mediaItem.mediaMetadata.albumTitle?.toString() != album) {
                sleepAlbum = null
                _sleep.value = null
                controller?.pause()
            }
            publish()
        }
        override fun onPlaybackStateChanged(playbackState: Int) = publish()
        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) = publish()
        override fun onRepeatModeChanged(repeatMode: Int) = publish()
        override fun onEvents(player: Player, events: Player.Events) = publish()
    }

    fun connect() {
        if (controller != null) return
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            runCatching { future.get() }.onSuccess { c ->
                controller = c
                c.addListener(listener)
                publish()
                startTicker()
                restoreSleep()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun startTicker() {
        ticker?.cancel()
        ticker = scope.launch {
            while (true) {
                publish()
                delay(500)
            }
        }
    }

    private fun publish() {
        val c = controller ?: return
        val item = c.currentMediaItem
        _state.update {
            PlayerUiState(
                connected = true,
                isPlaying = c.isPlaying,
                title = item?.mediaMetadata?.title?.toString() ?: "",
                artist = item?.mediaMetadata?.artist?.toString() ?: "",
                artUri = item?.mediaMetadata?.artworkUri?.toString(),
                positionMs = c.currentPosition.coerceAtLeast(0L),
                durationMs = c.duration.coerceAtLeast(0L),
                hasNext = c.hasNextMediaItem(),
                hasPrevious = c.hasPreviousMediaItem(),
                shuffle = c.shuffleModeEnabled,
                repeat = c.repeatMode,
            )
        }
    }

    fun play(tracks: List<Track>, startIndex: Int) {
        val c = controller ?: return
        val items = tracks.map { track ->
            MediaItem.Builder()
                .setMediaId(track.id.toString())
                .setUri("content://media/external/audio/media/${track.id}")
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setAlbumTitle(track.album)
                        .setArtworkUri(android.net.Uri.parse(track.artUri))
                        .build(),
                )
                .build()
        }
        c.setMediaItems(items, startIndex, 0L)
        c.prepare()
        c.play()
    }

    /**
     * Queue remote songs. The item carries our own scheme and the data source resolves the signed
     * url when the player opens it, so the queue never holds one and an expired one re-resolves.
     */
    fun playStream(songs: List<RemoteSong>, startIndex: Int) {
        val c = controller ?: return
        val items = songs.map { song ->
            val artwork = song.thumbnailUrl
            MediaItem.Builder()
                .setMediaId(song.videoId)
                .setUri("${StreamingRepository.SCHEME}://video/${song.videoId}")
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(song.title)
                        .setArtist(song.artist)
                        .setAlbumTitle(song.album)
                        .apply { artwork?.let { setArtworkUri(android.net.Uri.parse(it)) } }
                        .build(),
                )
                .build()
        }
        c.setMediaItems(items, startIndex, 0L)
        c.prepare()
        c.play()
    }

    fun toggle() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    /** Clear the queue: playback stops and nothing is left to resume. */
    fun clearQueue() {
        val c = controller ?: return
        c.pause()
        c.clearMediaItems()
    }

    fun next() = controller?.seekToNextMediaItem()
    fun previous() = controller?.seekToPreviousMediaItem()
    fun seekTo(ms: Long) = controller?.seekTo(ms)
    fun seekToFraction(fraction: Float) {
        val c = controller ?: return
        if (c.duration > 0) c.seekTo((c.duration * fraction).toLong())
    }
    fun toggleShuffle() {
        val c = controller ?: return
        c.shuffleModeEnabled = !c.shuffleModeEnabled
    }
    fun cycleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    /** Sleep timer: a number of minutes from now, or "album" for the end of the current album. */
    private val _sleep = MutableStateFlow<String?>(null)
    val sleep: StateFlow<String?> = _sleep.asStateFlow()
    private var sleepJob: Job? = null
    private var sleepAlbum: String? = null

    /**
     * Where the deadline lives between processes. A timer the app forgets is worse than no timer:
     * the person went to sleep trusting it.
     */
    private val sleepStore = context.getSharedPreferences("nagham_sleep", Context.MODE_PRIVATE)

    fun setSleep(choice: String?) {
        sleepJob?.cancel()
        sleepJob = null
        sleepAlbum = null
        _sleep.value = choice
        val deadline = SleepTimer.deadlineFor(choice, System.currentTimeMillis())
        if (deadline != null) {
            sleepStore.edit().putLong(KEY_DEADLINE, deadline).putString(KEY_CHOICE, choice).apply()
            arm(deadline)
            return
        }
        sleepStore.edit().clear().apply()
        if (choice == "album") {
            sleepAlbum = controller?.currentMediaItem?.mediaMetadata?.albumTitle?.toString()
        }
    }

    /** Sleeps until [deadlineMs], then pauses. Safe to call again after a restart. */
    private fun arm(deadlineMs: Long) {
        sleepJob?.cancel()
        sleepJob = scope.launch {
            val left = SleepTimer.remaining(deadlineMs, System.currentTimeMillis())
            if (left > 0L) delay(left)
            controller?.pause()
            _sleep.value = null
            sleepStore.edit().clear().apply()
        }
    }

    /**
     * A timer that was running when the process died is re-armed with what is left of it. A deadline
     * that has already passed is dropped: there is nothing to pause, playback did not survive either.
     */
    private fun restoreSleep() {
        val deadline = sleepStore.getLong(KEY_DEADLINE, 0L)
        if (deadline <= 0L) return
        if (SleepTimer.remaining(deadline, System.currentTimeMillis()) <= 0L) {
            sleepStore.edit().clear().apply()
            return
        }
        val choice = sleepStore.getString(KEY_CHOICE, null) ?: return
        _sleep.value = choice
        arm(deadline)
    }

    private companion object {
        const val KEY_DEADLINE = "deadline_ms"
        const val KEY_CHOICE = "choice"
    }

    fun release() {
        sleepJob?.cancel()
        ticker?.cancel()
        controller?.removeListener(listener)
        controller?.release()
        controller = null
    }
}
