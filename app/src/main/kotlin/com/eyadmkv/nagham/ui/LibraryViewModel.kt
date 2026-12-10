package com.eyadmkv.nagham.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.eyadmkv.nagham.NaghamApp
import com.eyadmkv.nagham.data.model.Library
import com.eyadmkv.nagham.data.model.Track
import com.eyadmkv.nagham.data.prefs.Prefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LibraryState(
    val permission: Boolean = false,
    val loading: Boolean = false,
    val library: Library = Library.Empty,
    /** True only once a scan has actually succeeded, so callers can tell it from "not yet". */
    val scanned: Boolean = false,
    /**
     * Completed scan attempts, successful or not. Callers waiting on a scan watch this instead of
     * the [loading] transition, which Compose can conflate away when an attempt fails quickly.
     */
    val scanAttempts: Int = 0,
)

class LibraryViewModel(private val app: NaghamApp) : ViewModel() {

    private val _state = MutableStateFlow(LibraryState())
    val state: StateFlow<LibraryState> = _state

    val playback = app.playback.state
    val prefs: StateFlow<Prefs> = app.settings.flow.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        Prefs(),
    )

    fun setDigits(value: String) {
        viewModelScope.launch { app.settings.setDigits(value) }
    }

    fun setLocale(value: String) {
        viewModelScope.launch { app.settings.setLocale(value) }
    }

    fun toggleFavourite(id: Long) {
        viewModelScope.launch { app.settings.toggleFavourite(id) }
    }

    fun setSortOrder(value: String) {
        viewModelScope.launch { app.settings.setSortOrder(value) }
    }

    fun setStreaming(value: Boolean) {
        viewModelScope.launch { app.settings.setStreaming(value) }
    }

    fun setResume(value: Boolean) {
        viewModelScope.launch { app.settings.setResume(value) }
    }

    fun setReduceMotion(value: Boolean) {
        viewModelScope.launch { app.settings.setReduceMotion(value) }
    }

    private val _lyrics = MutableStateFlow<com.eyadmkv.nagham.data.lyrics.Lyrics?>(null)
    val lyrics: StateFlow<com.eyadmkv.nagham.data.lyrics.Lyrics?> = _lyrics

    /**
     * How far the lookup for the track on screen has got.
     *
     * [lyrics] on its own cannot say: it is null both while the words are still coming and when
     * the chain has finished and found none. The player's pane draws those two differently — a
     * placeholder while it waits, and a plain "no lyrics for this track" once it knows — so it
     * needs the difference, and this is where it is kept.
     */
    private val _lyricsLookup = MutableStateFlow(LyricsProviderState.NOT_FETCHED)
    val lyricsLookup: StateFlow<LyricsProviderState> = _lyricsLookup

    private var lyricsTrackId: Long? = null

    /** The stream the pane is showing, so a late answer for the previous track is dropped. */
    private var lyricsStreamId: String? = null

    /** The words for [track], from the file first and the chain after it. */
    fun loadLyrics(track: Track?) {
        if (track == null) {
            lyricsTrackId = null
            lyricsStreamId = null
            _lyrics.value = null
            _lyricsLookup.value = LyricsProviderState.NOT_FETCHED
            return
        }
        if (lyricsTrackId == track.id && _lyrics.value != null) return
        lyricsTrackId = track.id
        lyricsStreamId = null
        _lyrics.value = null
        _lyricsLookup.value = LyricsProviderState.FETCHING
        viewModelScope.launch {
            // A failed cache read or write must not take the process with it: the player opens
            // this lookup every time it is shown, so an error would crash it on every open.
            // No lyrics is the answer in that case. Cancellation still stops the coroutine.
            val found = runCatching { app.lyrics.forTrack(track) }.getOrElse { error ->
                if (error is kotlinx.coroutines.CancellationException) throw error
                null
            }
            if (lyricsTrackId == track.id) {
                // A set with no lines is a miss, not a find: there is nothing to draw from it, and
                // holding it as found would leave the pane's placeholder up for good.
                val usable = found?.takeIf { it.lines.isNotEmpty() }
                _lyrics.value = usable
                _lyricsLookup.value =
                    if (usable == null) LyricsProviderState.NOT_FOUND else LyricsProviderState.FOUND
            }
        }
    }

    /**
     * The words for a stream.
     *
     * A stream is not a library track: the session's media id is a video id and no row carries it,
     * so [loadLyrics] was being handed null for every streamed track and the pane sat on its
     * placeholder for good - the state never left NOT_FETCHED, which is neither words nor a
     * finding. The query is built from what the player is showing instead.
     */
    fun loadLyricsForStream(player: com.eyadmkv.nagham.playback.PlayerUiState) {
        val mediaId = player.mediaId?.takeIf { it.isNotBlank() } ?: return loadLyrics(null)
        if (lyricsStreamId == mediaId && _lyrics.value != null) return
        lyricsTrackId = null
        lyricsStreamId = mediaId
        _lyrics.value = null
        _lyricsLookup.value = LyricsProviderState.FETCHING
        viewModelScope.launch {
            val found = runCatching {
                app.lyrics.forStream(
                    mediaId = mediaId,
                    title = player.title,
                    artist = player.artist,
                    album = player.album.orEmpty(),
                    durationMs = player.durationMs,
                )
            }.getOrElse { error ->
                if (error is kotlinx.coroutines.CancellationException) throw error
                null
            }
            if (lyricsStreamId == mediaId) {
                val usable = found?.takeIf { it.lines.isNotEmpty() }
                _lyrics.value = usable
                _lyricsLookup.value =
                    if (usable == null) LyricsProviderState.NOT_FOUND else LyricsProviderState.FOUND
            }
        }
    }

    fun setOnlineLyrics(value: Boolean) {
        viewModelScope.launch { app.settings.setOnlineLyrics(value) }
    }

    fun setFollowArtwork(enabled: Boolean) {
        viewModelScope.launch { app.settings.setFollowArtwork(enabled) }
    }

    fun setPalette(id: String) {
        viewModelScope.launch { app.settings.setPalette(id) }
    }

    fun setCustomAccent(argb: Int) {
        viewModelScope.launch { app.settings.setCustomAccent(argb) }
    }

    fun setPermission(granted: Boolean) {
        _state.update { it.copy(permission = granted) }
        if (granted) refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val result = runCatching { app.media.scan() }
            _state.update {
                it.copy(
                    library = result.getOrElse { Library.Empty },
                    loading = false,
                    scanned = result.isSuccess,
                    scanAttempts = it.scanAttempts + 1,
                )
            }
        }
    }

    fun play(tracks: List<Track>, startIndex: Int) {
        app.playback.play(tracks, startIndex)
        viewModelScope.launch {
            tracks.getOrNull(startIndex)?.let { track ->
                app.database.dao().logPlay(com.eyadmkv.nagham.data.db.PlayEventEntity(trackId = track.id))
                app.database.dao().savePosition(
                    com.eyadmkv.nagham.data.db.PositionEntity(
                        key = "last",
                        trackId = track.id,
                        positionMs = 0L,
                    ),
                )
            }
        }
    }

    fun playbackConnection() = app.playback

    /** The newer build the manifest offers, or null when this one is current. */
    private val _update = MutableStateFlow<com.eyadmkv.nagham.data.update.UpdateInfo?>(null)
    val update: StateFlow<com.eyadmkv.nagham.data.update.UpdateInfo?> = _update

    private val _updateChecked = MutableStateFlow(false)
    val updateChecked: StateFlow<Boolean> = _updateChecked

    /** 0..100 while the APK downloads, null when nothing is downloading. */
    private val _updateProgress = MutableStateFlow<Int?>(null)
    val updateProgress: StateFlow<Int?> = _updateProgress

    /** The last download or install failure, in the app's language. */
    private val _updateError = MutableStateFlow<String?>(null)
    val updateError: StateFlow<String?> = _updateError

    /**
     * The installer answers the session later, after the download coroutine is done, so its
     * failure is picked up here rather than from a return value.
     */
    private val installOutcome = viewModelScope.launch {
        com.eyadmkv.nagham.data.update.UpdateInstallState.message.collect { text ->
            if (text != null) _updateError.value = text
        }
    }

    /** Fetches the offered APK, checks it against the manifest hash, and hands it to the installer. */
    fun installUpdate(context: android.content.Context) {
        val info = _update.value ?: return
        if (_updateProgress.value != null) return
        viewModelScope.launch {
            _updateError.value = null
            _updateProgress.value = 0
            runCatching {
                val apk = com.eyadmkv.nagham.data.update.UpdateInstaller.download(
                    context.applicationContext,
                    info,
                ) { percent -> _updateProgress.value = percent }
                _updateProgress.value = 100
                com.eyadmkv.nagham.data.update.UpdateInstaller.install(context.applicationContext, apk)
            }.onFailure { _updateError.value = it.message ?: S.s156 }
            _updateProgress.value = null
        }
    }

    fun checkForUpdate() {
        viewModelScope.launch {
            val found = com.eyadmkv.nagham.data.update.UpdateGate.check(
                currentVersionCode = com.eyadmkv.nagham.BuildConfig.VERSION_CODE,
                userAgent = "Nagham/" + com.eyadmkv.nagham.BuildConfig.VERSION_NAME,
            )
            _update.value = found
            _updateChecked.value = true
        }
    }

    /** Playlists as stored, oldest first, with how many tracks each holds. */
    val playlists: StateFlow<List<com.eyadmkv.nagham.data.db.PlaylistEntity>> =
        app.database.dao().playlists().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val playlistCounts: StateFlow<Map<Long, Int>> =
        app.database.dao().playlistCounts()
            .map { counts -> counts.associate { it.playlistId to it.count } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    /** Creates a playlist, optionally with the tracks that asked for it already inside. */
    fun createPlaylist(
        name: String,
        trackIds: List<Long> = emptyList(),
        onCreated: (Long) -> Unit = {},
    ) = viewModelScope.launch {
        val clean = name.trim().ifBlank { S.s199 }
        val dao = app.database.dao()
        val id = app.database.withTransaction {
            val playlistId = dao.upsertPlaylist(com.eyadmkv.nagham.data.db.PlaylistEntity(name = clean))
            if (trackIds.isNotEmpty()) {
                dao.upsertPlaylistTracks(
                    trackIds.mapIndexed { index, trackId ->
                        com.eyadmkv.nagham.data.db.PlaylistTrackEntity(
                            playlistId = playlistId,
                            position = index,
                            trackId = trackId,
                        )
                    },
                )
            }
            playlistId
        }
        onCreated(id)
    }

    /**
     * Adds an imported `.m3u8` to a playlist: the one the person is looking at when [intoPlaylistId]
     * names one, a new one otherwise. Entries match by absolute path first, then by the
     * "artist - title" their `#EXTINF` line carried, then by the tail of a path, so a file written
     * on another device with relative paths still lands.
     */
    fun importPlaylist(
        name: String,
        entries: List<Pair<String, String?>>,
        intoPlaylistId: Long? = null,
    ) = viewModelScope.launch {
        val library = _state.value.library.tracks
        val byPath = library.associateBy { it.path }
        val byName = library.associateBy { it.artist + " - " + it.title }
        val picked = entries.mapNotNull { (entry, title) ->
            byPath[entry]
                ?: title?.let { byName[it] }
                ?: library.firstOrNull { it.path.endsWith("/" + entry) }
        }.distinctBy { it.id }
        if (picked.isEmpty()) return@launch
        val dao = app.database.dao()
        // One transaction: the playlist only becomes visible once every imported track is in,
        // and an append can never be overwritten by the rest of the import.
        app.database.withTransaction {
            val id = intoPlaylistId?.takeIf { dao.playlistExists(it) > 0 }
                ?: dao.upsertPlaylist(
                    com.eyadmkv.nagham.data.db.PlaylistEntity(name = name.ifBlank { S.s200 }),
                )
            var next = dao.lastPosition(id) + 1
            dao.upsertPlaylistTracks(
                picked.map { track ->
                    com.eyadmkv.nagham.data.db.PlaylistTrackEntity(
                        playlistId = id,
                        position = next++,
                        trackId = track.id,
                    )
                },
            )
        }
    }

    fun addToPlaylist(playlistId: Long, trackId: Long) = addTracksToPlaylist(playlistId, listOf(trackId))

    /**
     * Appends every track in one transaction. Positions are read and written inside the same
     * serialized block, so two adds can never allocate the same position and a whole album
     * lands or none of it does.
     */
    fun addTracksToPlaylist(playlistId: Long, trackIds: List<Long>) = viewModelScope.launch {
        if (trackIds.isEmpty()) return@launch
        val dao = app.database.dao()
        app.database.withTransaction {
            // A playlist deleted between the tap and this write takes nothing with it.
            if (dao.playlistExists(playlistId) == 0) return@withTransaction
            var next = dao.lastPosition(playlistId) + 1
            dao.upsertPlaylistTracks(
                trackIds.map { trackId ->
                    com.eyadmkv.nagham.data.db.PlaylistTrackEntity(
                        playlistId = playlistId,
                        position = next++,
                        trackId = trackId,
                    )
                },
            )
        }
    }

    fun removeFromPlaylist(playlistId: Long, trackId: Long) = viewModelScope.launch {        app.database.dao().removeTrack(playlistId, trackId)
    }

    fun deletePlaylist(id: Long) = viewModelScope.launch {
        val dao = app.database.dao()
        // One transaction, so an append can never land between the clear and the delete and
        // leave a batch attached to a playlist that no longer exists.
        app.database.withTransaction {
            dao.clearPlaylistTracks(id)
            dao.deletePlaylist(id)
        }
    }

    /** The tracks of one playlist, resolved against the scanned library. */
    fun playlistTracks(id: Long): kotlinx.coroutines.flow.Flow<List<Track>> =
        kotlinx.coroutines.flow.combine(
            app.database.dao().playlistTracks(id),
            state,
        ) { rows, libraryState ->
            val byId = libraryState.library.tracks.associateBy { it.id }
            rows.sortedBy { it.position }.mapNotNull { byId[it.trackId] }
        }

    // ---------------------------------------------------------- audio quality

    /**
     * The extractor reads this on each request, so the row in Settings is not a promise for the
     * next launch: the next track already uses it.
     */
    init {
        viewModelScope.launch {
            prefs.collect { current ->
                app.streaming.audioQuality =
                    if (current.audioQuality == "auto") {
                        com.metrolist.innertubex.extraction.AudioQuality.AUTO
                    } else {
                        com.metrolist.innertubex.extraction.AudioQuality.HIGH
                    }
            }
        }
    }

    fun setAudioQuality(value: String) {
        viewModelScope.launch { app.settings.setAudioQuality(value) }
    }

    // ------------------------------------------------------------- downloads

    /**
     * The download queue. Restored here, before anything can start draining, so a task that was
     * mid-flight when the process died goes back in line instead of sitting in a state nothing
     * will ever finish.
     */
    private val downloads = com.eyadmkv.nagham.download.DownloadQueue(
        com.eyadmkv.nagham.download.FileDownloadStore(java.io.File(app.filesDir, "downloads/queue.json")),
    ).also { it.restore() }

    private val _downloadTasks = MutableStateFlow(downloads.visible + downloads.failed)
    val downloadTasks: StateFlow<List<com.eyadmkv.nagham.download.DownloadTask>> = _downloadTasks

    private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress

    private var draining = false

    /** Queues [song] for offline use and starts draining. The task id is the video id. */
    fun download(song: com.eyadmkv.nagham.data.streaming.RemoteSong) {
        download(song.videoId, song.title, song.artist)
    }

    /**
     * The same, for a caller that only has the player's own state: the player keeps the video id
     * and the two lines it draws, which is everything a download is named and looked up by.
     */
    fun download(videoId: String, title: String, artist: String) {
        if (videoId.isBlank()) return
        val dir = java.io.File(
            app.getExternalFilesDir(android.os.Environment.DIRECTORY_MUSIC) ?: app.filesDir,
            "Nagham",
        )
        downloads.enqueue(
            com.eyadmkv.nagham.download.DownloadTask(
                id = videoId,
                title = title,
                artist = artist,
                // The video id keeps the path unique: two uploads can share a title and an
                // artist, and the second one must not land on the first one's file.
                targetPath = java.io.File(dir, fileName(artist, title, videoId) + "-" + videoId + ".m4a").path,
            ),
        )
        publishDownloads()
        drain()
    }

    /** The person stopped it: the queue forgets the task and the partial file goes with it. */
    fun cancelDownload(id: String) {
        val task = downloads.task(id) ?: return
        runCatching { java.io.File(task.tempPath).delete() }
        downloads.remove(id)
        _downloadProgress.update { it - id }
        publishDownloads()
    }

    /**
     * A finished download the person wants gone.
     *
     * The record only goes once the audio is actually gone. A delete that fails - the file is
     * open somewhere, the volume is read-only - leaves the row in place so the person can try
     * again, rather than leaving a file on disk that the app no longer admits to.
     */
    fun removeDownload(id: String) {
        val task = downloads.task(id) ?: return
        val published = task.publishedUri
        if (published != null) {
            // Published into the media collection: deleting the row deletes the file, and the
            // private path it was staged at is long gone.
            val removed = runCatching {
                app.contentResolver.delete(android.net.Uri.parse(published), null, null) > 0
            }.getOrDefault(false)
            if (!removed) return
            downloads.remove(id)
            publishDownloads()
            refresh()
            return
        }
        if (task.state == com.eyadmkv.nagham.download.DownloadState.Done) {
            val file = java.io.File(task.targetPath)
            // Downloads made before the path carried the video id can share a file. The file is
            // only removed when no other finished download still points at it.
            val shared = downloads.visible.any {
                it.id != id &&
                    it.state == com.eyadmkv.nagham.download.DownloadState.Done &&
                    it.targetPath == task.targetPath
            }
            if (!shared && file.exists()) {
                runCatching { file.delete() }
                if (file.exists()) return
            }
        }
        downloads.remove(id)
        publishDownloads()
    }

    /**
     * Failed tasks are published too. A download that quietly disappears is the worst outcome:
     * the person asked for it, and the row is where they find out it did not happen.
     */
    private fun publishDownloads() {
        _downloadTasks.value = downloads.visible + downloads.failed
    }

    /**
     * Drains the queue on IO. One pass per attempt: a task that failed is back in line, and the
     * worker's `except` set stops it spending all three attempts before anything else runs.
     */
    private fun drain() {
        if (draining) return
        draining = true
        var finished = false
        viewModelScope.launch {
            try {
                val publisher = com.eyadmkv.nagham.download.DownloadPublisher(app)
                val worker = com.eyadmkv.nagham.download.DownloadWorker(
                    queue = downloads,
                    publish = { task, file -> publisher.publish(task, file) },
                    fetch = { task, sink ->
                        app.streaming.download(task.id, sink) { written, total ->
                            if (total > 0L) {
                                _downloadProgress.update {
                                    it + (task.id to (written.toFloat() / total).coerceIn(0f, 1f))
                                }
                            }
                        }.getOrThrow()
                    },
                )
                while (true) {
                    val outcomes = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        worker.drain()
                    }
                    outcomes.forEach { outcome ->
                        if (outcome is com.eyadmkv.nagham.download.DownloadWorker.Outcome.Done) {
                            _downloadProgress.update { it - outcome.id }
                        }
                    }
                    publishDownloads()
                    if (outcomes.any { it is com.eyadmkv.nagham.download.DownloadWorker.Outcome.Done }) {
                        // The file is in the media collection now; the library is a MediaStore
                        // query, so it only shows up after a scan.
                        finished = true
                    }
                    val again = outcomes.any {
                        it is com.eyadmkv.nagham.download.DownloadWorker.Outcome.Failed && it.retrying
                    }
                    if (!again) break
                }
                if (finished) refresh()
            } finally {
                draining = false
                publishDownloads()
            }
        }
    }

    /** A file name a filesystem will take: the two names, no separators, bounded length. */
    private fun fileName(song: com.eyadmkv.nagham.data.streaming.RemoteSong): String =
        fileName(song.artist, song.title, song.videoId)

    private fun fileName(artist: String, title: String, videoId: String): String {
        val raw = listOf(artist, title).filter { it.isNotBlank() }.joinToString(" - ")
        // 60 characters, not 120: Arabic is two bytes a letter in UTF-8, and the id and the
        // temporary suffix have to fit inside the 255-byte limit on a file name as well.
        return raw.replace(Regex("""[/\\:*?"<>|\u0000-\u001F]"""), "_").trim().take(60)
            .ifBlank { videoId }
    }

    class Factory(private val app: NaghamApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = LibraryViewModel(app) as T
    }
}
