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

    private var lyricsTrackId: Long? = null

    /** The words for [track], from the file first and the chain after it. */
    fun loadLyrics(track: Track?) {
        if (track == null) {
            lyricsTrackId = null
            _lyrics.value = null
            return
        }
        if (lyricsTrackId == track.id && _lyrics.value != null) return
        lyricsTrackId = track.id
        _lyrics.value = null
        viewModelScope.launch {
            val found = app.lyrics.forTrack(track)
            if (lyricsTrackId == track.id) _lyrics.value = found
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

    class Factory(private val app: NaghamApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = LibraryViewModel(app) as T
    }
}
