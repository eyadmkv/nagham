package com.eyadmkv.nagham.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.eyadmkv.nagham.NaghamApp
import com.eyadmkv.nagham.data.model.Library
import com.eyadmkv.nagham.data.model.Track
import com.eyadmkv.nagham.data.prefs.Prefs
import kotlinx.coroutines.flow.MutableStateFlow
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

    class Factory(private val app: NaghamApp) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = LibraryViewModel(app) as T
    }
}
