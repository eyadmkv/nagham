package com.eyadmkv.nagham.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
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

    fun setReduceMotion(value: Boolean) {
        viewModelScope.launch { app.settings.setReduceMotion(value) }
    }

    private val _lyrics = MutableStateFlow<com.eyadmkv.nagham.data.lyrics.Lyrics?>(null)
    val lyrics: StateFlow<com.eyadmkv.nagham.data.lyrics.Lyrics?> = _lyrics

    private val _lyricsLoading = MutableStateFlow(false)
    val lyricsLoading: StateFlow<Boolean> = _lyricsLoading

    private var lyricsKey: String? = null

    /**
     * The words for the current item: [track] when it is a file on the phone, [query] when the
     * item is a stream with no row in the library. The file's own tag and an .lrc beside it are
     * only tried for a real track; the cache and the provider chain are keyed by title, artist
     * and length, so both paths end up in the same place.
     */
    fun loadLyrics(track: Track?, query: com.eyadmkv.nagham.data.lyrics.LyricsQuery? = null) {
        val key = track?.let { "t:" + it.id }
            ?: query?.takeIf { it.title.isNotBlank() }
                ?.let { "q:${it.title}|${it.artist}|${it.durationMs / 1000}" }
        if (key == null) {
            lyricsKey = null
            _lyrics.value = null
            _lyricsLoading.value = false
            return
        }
        if (lyricsKey == key && (_lyrics.value != null || _lyricsLoading.value)) return
        lyricsKey = key
        _lyrics.value = null
        _lyricsLoading.value = true
        viewModelScope.launch {
            val found = app.lyrics.forTrack(track, query)
            if (lyricsKey == key) {
                _lyrics.value = found
                _lyricsLoading.value = false
            }
        }
    }

    fun setOnlineLyrics(value: Boolean) {
        viewModelScope.launch { app.settings.setOnlineLyrics(value) }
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
            val library = runCatching { app.media.scan() }.getOrElse { Library.Empty }
            _state.update { it.copy(library = library, loading = false) }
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

    /** Creates a playlist, optionally with the track that asked for it already inside. */
    fun createPlaylist(
        name: String,
        firstTrackId: Long? = null,
        onCreated: (Long) -> Unit = {},
    ) = viewModelScope.launch {
        val clean = name.trim().ifBlank { S.s199 }
        val id = app.database.dao().upsertPlaylist(com.eyadmkv.nagham.data.db.PlaylistEntity(name = clean))
        if (firstTrackId != null) {
            app.database.dao().upsertPlaylistTrack(
                com.eyadmkv.nagham.data.db.PlaylistTrackEntity(playlistId = id, position = 0, trackId = firstTrackId),
            )
        }
        onCreated(id)
    }

    /**
     * Builds a playlist from an imported `.m3u8`: entries match by absolute path first, then by
     * the "artist - title" the file carried, so a file moved to another device still lands.
     */
    fun importPlaylist(name: String, entries: List<String>, titles: List<String>) = viewModelScope.launch {
        val library = _state.value.library.tracks
        val byPath = library.associateBy { it.path }
        val byName = library.associateBy { it.artist + " - " + it.title }
        val picked = entries.mapNotNull { entry ->
            byPath[entry] ?: byName[entry] ?: library.firstOrNull { it.path.endsWith("/" + entry) }
        }.ifEmpty {
            titles.mapNotNull { byName[it] }
        }.distinctBy { it.id }
        val id = app.database.dao().upsertPlaylist(
            com.eyadmkv.nagham.data.db.PlaylistEntity(name = name.ifBlank { S.s200 }),
        )
        picked.forEachIndexed { index, track ->
            app.database.dao().upsertPlaylistTrack(
                com.eyadmkv.nagham.data.db.PlaylistTrackEntity(
                    playlistId = id,
                    position = index,
                    trackId = track.id,
                ),
            )
        }
    }

    fun addToPlaylist(playlistId: Long, trackId: Long) = viewModelScope.launch {
        val next = app.database.dao().lastPosition(playlistId) + 1
        app.database.dao().upsertPlaylistTrack(
            com.eyadmkv.nagham.data.db.PlaylistTrackEntity(
                playlistId = playlistId,
                position = next,
                trackId = trackId,
            ),
        )
    }

    fun removeFromPlaylist(playlistId: Long, trackId: Long) = viewModelScope.launch {
        app.database.dao().removeTrack(playlistId, trackId)
    }

    fun deletePlaylist(id: Long) = viewModelScope.launch {
        app.database.dao().clearPlaylistTracks(id)
        app.database.dao().deletePlaylist(id)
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
        val dir = java.io.File(
            app.getExternalFilesDir(android.os.Environment.DIRECTORY_MUSIC) ?: app.filesDir,
            "Nagham",
        )
        downloads.enqueue(
            com.eyadmkv.nagham.download.DownloadTask(
                id = song.videoId,
                title = song.title,
                artist = song.artist,
                targetPath = java.io.File(dir, fileName(song) + ".m4a").path,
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

    /** A finished download the person wants gone. */
    fun removeDownload(id: String) {
        val task = downloads.task(id)
        if (task != null && task.state == com.eyadmkv.nagham.download.DownloadState.Done) {
            runCatching { java.io.File(task.targetPath).delete() }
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
        viewModelScope.launch {
            try {
                val worker = com.eyadmkv.nagham.download.DownloadWorker(
                    queue = downloads,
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
                    val again = outcomes.any {
                        it is com.eyadmkv.nagham.download.DownloadWorker.Outcome.Failed && it.retrying
                    }
                    if (!again) break
                }
            } finally {
                draining = false
                publishDownloads()
            }
        }
    }

    /** A file name a filesystem will take: the two names, no separators, bounded length. */
    private fun fileName(song: com.eyadmkv.nagham.data.streaming.RemoteSong): String {
        val raw = listOf(song.artist, song.title).filter { it.isNotBlank() }.joinToString(" - ")
        return raw.replace(Regex("""[/\\:*?"<>|\u0000-\u001F]"""), "_").trim().take(120)
            .ifBlank { song.videoId }
    }

    class Factory(private val app: NaghamApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = LibraryViewModel(app) as T
    }
}
