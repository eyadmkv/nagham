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
import com.eyadmkv.nagham.data.player.Song
import com.eyadmkv.nagham.data.player.SongAdapter
import com.eyadmkv.nagham.data.prefs.Settings
import com.eyadmkv.nagham.data.streaming.RemoteSong
import com.eyadmkv.nagham.data.streaming.StreamFailure
import com.eyadmkv.nagham.data.streaming.StreamingRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlayerUiState(
    val connected: Boolean = false,
    val isPlaying: Boolean = false,
    val title: String = "",
    val artist: String = "",
    /**
     * The item's album title, when the item carries one. The media item has always had it
     * (`setAlbumTitle`); the state dropped it on the way to the player, so the album was never
     * drawn even for a track that had one. Null means the item carries none - a stream's provider
     * often does not - and the player draws no album line at all.
     */
    val album: String? = null,
    /**
     * The release's own id: MediaStore's album id for a file, YouTube's browse id for a stream.
     * The album line under the title is drawn from [album], which is a name; this is what lets a
     * tap on it open the release the track actually came from.
     */
    val albumId: String? = null,
    /**
     * The artist's own id, when the item carries one. Streams usually carry none - the provider's
     * rows do not always link a channel - so the artist line falls back to a lookup by name, which
     * is what BitChord's player does with a credit that has no id behind it.
     */
    val artistId: String? = null,
    val artUri: String? = null,
    val positionMs: Long = 0L,
    /**
     * When [positionMs] was read, on `System.nanoTime()`'s clock.
     *
     * The playhead and the moment it was true are read together here, because this is the only
     * place that reads it. A consumer that assumed the sample was taken when it arrived ran the
     * lyrics ahead of the audio by however long the state took to reach it.
     */
    val sampledAtNanos: Long = 0L,
    val durationMs: Long = 0L,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    val shuffle: Boolean = false,
    val repeat: Int = 0,
    /** The item came from YouTube Music rather than from a file on the phone. */
    val isStream: Boolean = false,
    /**
     * The queue entry's own id: the video id for a stream, the MediaStore id for a file. It is what
     * the player screen hands a menu that acts on the item, so a menu never has to guess the track
     * back out of its title.
     */
    val mediaId: String? = null,
    /** Why the current item will not play, while it will not play. */
    val failure: StreamFailure? = null,
    /**
     * The session's queue in play order, as the player draws it.
     *
     * Read back from the session on every publish rather than kept alongside it, so what the queue
     * panel lists is what will actually play.
     */
    val queue: List<Song> = emptyList(),
    /** Where the playing entry sits in [queue]. */
    val queueIndex: Int = 0,
) {
    val progress: Float
        get() = if (durationMs <= 0L) 0f else (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
}

class PlaybackConnection(private val context: Context, private val settings: Settings) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controller: MediaController? = null
    private var ticker: Job? = null

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            publish()
            // A pause is the last chance to remember where the person was.
            if (!isPlaying) checkpoint(force = true)
        }
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            // "End of album": pause as soon as the queue moves to a different album. Both sides
            // are checked for a blank album: a streamed item carries none, and an empty string on
            // either side used to read as a change, so the timer fired on the first transition
            // rather than at the end of anything.
            val album = sleepAlbum
            val next = mediaItem?.mediaMetadata?.albumTitle?.toString()?.takeIf { it.isNotBlank() }
            if (album != null && next != null && next != album) {
                sleepAlbum = null
                _sleep.value = null
                controller?.pause()
            }
            publish()
            checkpoint(force = true)
        }
        override fun onPlaybackStateChanged(playbackState: Int) = publish()
        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            publish()
            checkpoint(force = true)
        }
        override fun onRepeatModeChanged(repeatMode: Int) {
            publish()
            checkpoint(force = true)
        }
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
                // The queue comes back before the UI can be touched, so an edit never lands on an
                // empty player and then gets overwritten by the restore.
                restoreQueue()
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
                checkpoint()
                delay(500)
            }
        }
    }

    private fun publish() {
        val c = controller ?: return
        val item = c.currentMediaItem
        val positionMs = c.currentPosition.coerceAtLeast(0L)
        val sampledAtNanos = System.nanoTime()
        _state.update {
            PlayerUiState(
                connected = true,
                isPlaying = c.isPlaying,
                title = item?.mediaMetadata?.title?.toString() ?: "",
                artist = item?.mediaMetadata?.artist?.toString() ?: "",
                album = item?.mediaMetadata?.albumTitle?.toString()?.takeIf { it.isNotBlank() },
                albumId = item?.mediaMetadata?.extras
                    ?.getString(com.eyadmkv.nagham.data.player.SongAdapter.EXTRA_ALBUM_ID),
                artistId = item?.mediaMetadata?.extras
                    ?.getString(com.eyadmkv.nagham.data.player.SongAdapter.EXTRA_ARTIST_ID),
                artUri = item?.mediaMetadata?.artworkUri?.toString(),
                positionMs = positionMs,
                sampledAtNanos = sampledAtNanos,
                durationMs = c.duration.coerceAtLeast(0L),
                hasNext = c.hasNextMediaItem(),
                hasPrevious = c.hasPreviousMediaItem(),
                shuffle = c.shuffleModeEnabled,
                repeat = c.repeatMode,
                isStream = item?.localConfiguration?.uri?.scheme == StreamingRepository.SCHEME,
                mediaId = item?.mediaId,
                failure = PlaybackFailure.current,
                queue = (0 until c.mediaItemCount).map { SongAdapter.fromMediaItem(c.getMediaItemAt(it)) },
                queueIndex = c.currentMediaItemIndex,
            )
        }
    }

    fun play(tracks: List<Track>, startIndex: Int) {
        val c = controller ?: return
        val items = tracks.map { track ->
            MediaItem.Builder()
                .setMediaId(track.id.toString())
                .setUri(com.eyadmkv.nagham.data.media.MediaStoreRepository.trackUri(track))
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(track.title)
                        .setArtist(track.artist)
                        .setAlbumTitle(track.album)
                        .setArtworkUri(android.net.Uri.parse(track.artUri))
                        .setExtras(
                            android.os.Bundle().apply {
                                putString(
                                    com.eyadmkv.nagham.data.player.SongAdapter.EXTRA_ALBUM_ID,
                                    track.albumId.toString(),
                                )
                            },
                        )
                        .build(),
                )
                .build()
        }
        c.setMediaItems(items, startIndex, 0L)
        c.prepare()
        c.play()
        orderBeforeShuffle = emptyList()
        checkpoint(force = true)
    }

    /**
     * Queue remote songs. The item carries our own scheme and the data source resolves the signed
     * url when the player opens it, so the queue never holds one and an expired one re-resolves.
     */
    fun playStream(songs: List<RemoteSong>, startIndex: Int) {
        val c = controller ?: return
        val items = songs.map { song ->
            MediaItem.Builder()
                .setMediaId(song.videoId)
                .setUri("${StreamingRepository.SCHEME}://video/${song.videoId}")
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(song.title)
                        .setArtist(song.artist)
                        .setAlbumTitle(song.album)
                        .apply {
                            val local = artwork.uriFor(song.thumbnailUrl)
                            if (local != null) setArtworkUri(android.net.Uri.parse(local))
                            // The album line on a streamed track opens the release this row
                            // named. A row on an album page names no album of its own, so there is
                            // nothing to carry and the line stays as it was.
                            song.albumId?.let {
                                setExtras(
                                    android.os.Bundle().apply {
                                        putString(
                                            com.eyadmkv.nagham.data.player.SongAdapter.EXTRA_ALBUM_ID,
                                            it,
                                        )
                                    },
                                )
                            }
                        }
                        .build(),
                )
                .build()
        }
        c.setMediaItems(items, startIndex, 0L)
        c.prepare()
        c.play()
        orderBeforeShuffle = emptyList()
        checkpoint(force = true)
        // Covers come down while the music plays; the next time this queue is built they are files.
        songs.forEach { artwork.prefetch(it.thumbnailUrl) }
    }

    fun toggle() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    /** Clear the queue: playback stops and nothing is left to resume. */
    fun clearQueue() {
        val c = controller ?: return
        clears++
        c.pause()
        c.clearMediaItems()
        queueStore.clear()
        lastSavedPositionMs = -1L
        orderBeforeShuffle = emptyList()
    }

    /** Play the queue entry at [index], from its start. */
    fun jumpToQueueIndex(index: Int) {
        val c = controller ?: return
        if (index in 0 until c.mediaItemCount) c.seekTo(index, 0L)
    }

    /**
     * Drop the entry at [index] from the queue.
     *
     * The snapshot is written straight away rather than at the next checkpoint, so a queue edited
     * and then killed does not come back holding the row that was removed.
     */
    fun removeFromQueue(index: Int) {
        val c = controller ?: return
        if (index !in 0 until c.mediaItemCount) return
        c.removeMediaItem(index)
        checkpoint(force = true)
    }

    /** Move the entry at [from] to [to]; what is playing keeps playing. */
    fun moveInQueue(from: Int, to: Int) {
        val c = controller ?: return
        if (from !in 0 until c.mediaItemCount || to !in 0 until c.mediaItemCount) return
        c.moveMediaItem(from, to)
        checkpoint(force = true)
    }

    fun next() = controller?.seekToNextMediaItem()
    fun previous() = controller?.seekToPreviousMediaItem()
    fun seekTo(ms: Long) = controller?.seekTo(ms)
    fun seekToFraction(fraction: Float) {
        val c = controller ?: return
        if (c.duration > 0) c.seekTo((c.duration * fraction).toLong())
    }
    /**
     * Shuffle remembers the order it found, and turning it off puts that order back with the same
     * song still playing at the same second. The played history is the player's own timeline, which
     * is why the order is restored rather than rebuilt from scratch.
     */
    fun toggleShuffle() {
        val c = controller ?: return
        if (!c.shuffleModeEnabled) {
            orderBeforeShuffle = (0 until c.mediaItemCount).map { c.getMediaItemAt(it).mediaId }
            c.shuffleModeEnabled = true
            return
        }
        val currentId = c.currentMediaItem?.mediaId
        val position = c.currentPosition
        val wasPlaying = c.isPlaying
        val items = (0 until c.mediaItemCount).map { c.getMediaItemAt(it) }
        val saved = orderBeforeShuffle
        c.shuffleModeEnabled = false
        val entries = items.map {
            QueueItem(
                mediaId = it.mediaId,
                uri = it.localConfiguration?.uri?.toString() ?: "",
            )
        }
        val restored = if (saved.isEmpty()) null else ShuffleRestore.restore(saved, entries)
        if (restored != null) {
            val byId = items.associateBy { it.mediaId }
            val ordered = restored.mapNotNull { byId[it.mediaId] }
            val index = ordered.indexOfFirst { it.mediaId == currentId }.coerceAtLeast(0)
            if (ordered.isNotEmpty()) {
                c.setMediaItems(ordered, index, position)
                c.prepare()
                if (wasPlaying) c.play()
            }
        }
        orderBeforeShuffle = emptyList()
        checkpoint(force = true)
    }
    fun cycleRepeat() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        checkpoint(force = true)
    }

    // ----------------------------------------------------------------- queue

    /**
     * The queue survives the process: what was playing, where in it, how far into the track, and
     * the shuffle and repeat state. One position per queue occurrence, because the same song can
     * sit in the queue twice and each copy is at a different place.
     */
    private val queueStore: QueuePersistence =
        FileQueueStore(java.io.File(context.filesDir, "playback/queue.json"))

    /**
     * Bumped whenever the owner empties the player. A launch restore that started before the clear
     * must not put the queue back, whether or not deleting the snapshot succeeded.
     */
    private var clears = 0

    /**
     * Mirrors the resume switch: with it off the queue is not written down at all. It starts false
     * so nothing is written before the stored preference has actually been read.
     */
    private var rememberQueue = false

    /** Covers on disk, so the session does not refetch them and shows art offline. */
    private val artwork = ArtworkCache(java.io.File(context.filesDir, "artwork"))

    private var lastSavedPositionMs = -1L
    private var orderBeforeShuffle: List<String> = emptyList()

    init {
        // Resume governs remembering, not only restoring. With it off nothing is written, and a
        // snapshot left from when it was on is dropped: the switch says the app does not keep where
        // you stopped, so it should not keep the queue's tracks and URIs either.
        scope.launch {
            settings.flow.collect { prefs ->
                rememberQueue = prefs.resume
                if (!prefs.resume) {
                    queueStore.clear()
                    // Nothing is on disk now, so the next checkpoint must not think this position
                    // has already been written: turning the switch back on has to write it again.
                    lastSavedPositionMs = -1L
                }
            }
        }
    }

    private fun snapshot(): QueueSnapshot? {
        val c = controller ?: return null
        if (c.mediaItemCount == 0) return null
        val items = (0 until c.mediaItemCount).map { position ->
            val item = c.getMediaItemAt(position)
            val meta = item.mediaMetadata
            QueueItem(
                mediaId = item.mediaId,
                uri = item.localConfiguration?.uri?.toString() ?: "",
                title = meta.title?.toString() ?: "",
                artist = meta.artist?.toString() ?: "",
                album = meta.albumTitle?.toString() ?: "",
                artworkUri = meta.artworkUri?.toString(),
                albumId = meta.extras
                    ?.getString(com.eyadmkv.nagham.data.player.SongAdapter.EXTRA_ALBUM_ID),
                artistId = meta.extras
                    ?.getString(com.eyadmkv.nagham.data.player.SongAdapter.EXTRA_ARTIST_ID),
            )
        }
        return QueueSnapshot(
            items = items,
            index = c.currentMediaItemIndex.coerceIn(0, items.lastIndex),
            positionMs = c.currentPosition.coerceAtLeast(0L),
            shuffle = c.shuffleModeEnabled,
            repeatMode = c.repeatMode,
            orderBeforeShuffle = orderBeforeShuffle,
        )
    }

    private fun checkpoint(force: Boolean = false) {
        if (!rememberQueue) return
        val c = controller ?: return
        if (!QueueCheckpoint.due(lastSavedPositionMs, c.currentPosition, force)) return
        val saved = snapshot() ?: return
        // Only a write that landed moves the marker. A failed one clears it, so the next tick tries
        // the same position again even when the player has not moved, forced save or not.
        lastSavedPositionMs = if (queueStore.save(saved)) saved.positionMs else -1L
    }

    /**
     * Puts the queue back after a restart, paused at the saved position. It does not start playing:
     * a phone in a pocket should not make a sound because it was opened.
     */
    private fun restoreQueue() {
        val c = controller ?: return
        if (c.mediaItemCount > 0) return
        val clearsBefore = clears
        // "Resume where you stopped" is a real switch: with it off nothing is written down and
        // nothing is put back, so the app opens with an empty player.
        scope.launch {
            if (!settings.flow.first().resume) {
                // Off means nothing is kept, so a snapshot left from when it was on goes now rather
                // than waiting on the collector: a launch with the switch already off must not
                // leave one behind if that emission is late.
                queueStore.clear()
                lastSavedPositionMs = -1L
                return@launch
            }
            // Reading the pref is a suspension point, so by now playback can have started, or the
            // owner can have cleared the queue. Both are checked after the wait: the snapshot is
            // read here rather than before it, and a clear also invalidates this restore outright.
            if (c.mediaItemCount > 0 || clears != clearsBefore) return@launch
            val saved = queueStore.load() ?: return@launch
            if (saved.isEmpty) return@launch
            putBack(c, saved)
        }
    }

    private fun putBack(c: MediaController, saved: QueueSnapshot) {
        val items = saved.items.map { entry ->
            MediaItem.Builder()
                .setMediaId(entry.mediaId)
                .setUri(entry.uri)
                .setMediaMetadata(
                    MediaMetadata.Builder()
                        .setTitle(entry.title)
                        .setArtist(entry.artist)
                        .setAlbumTitle(entry.album)
                        .apply {
                            val local = artwork.uriFor(entry.artworkUri)
                            if (local != null) setArtworkUri(android.net.Uri.parse(local))
                            val ids = android.os.Bundle()
                            entry.albumId?.let {
                                ids.putString(
                                    com.eyadmkv.nagham.data.player.SongAdapter.EXTRA_ALBUM_ID,
                                    it,
                                )
                            }
                            entry.artistId?.let {
                                ids.putString(
                                    com.eyadmkv.nagham.data.player.SongAdapter.EXTRA_ARTIST_ID,
                                    it,
                                )
                            }
                            if (!ids.isEmpty) setExtras(ids)
                        }
                        .build(),
                )
                .build()
        }
        orderBeforeShuffle = saved.orderBeforeShuffle
        c.setMediaItems(items, saved.index.coerceIn(0, items.lastIndex), saved.positionMs)
        c.repeatMode = saved.repeatMode
        c.shuffleModeEnabled = saved.shuffle
        c.prepare()
        lastSavedPositionMs = saved.positionMs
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
            // Nothing to end when the item has no album - a stream, or an untagged file - so no
            // timer is armed rather than one that fires on the next track.
            sleepAlbum = controller?.currentMediaItem?.mediaMetadata?.albumTitle?.toString()
                ?.takeIf { it.isNotBlank() }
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
