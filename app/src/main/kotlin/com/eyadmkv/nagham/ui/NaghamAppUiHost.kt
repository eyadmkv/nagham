/*
 * Written for Nagham on 2026-12-10, as part of the BitChord player port
 * (github.com/kushagrasinghx/BitChord, commit 06b6585, GPL-3.0).
 *
 * The shared pages and the player's queue ask the app for a few settings and for which tracks are on
 * disk. Nagham answers from its own preferences. What Nagham has no equivalent for — pinned
 * playlists and Apple Music motion covers — is answered empty rather than invented.
 */
package com.eyadmkv.nagham.ui

import androidx.compose.runtime.Composable
import com.eyadmkv.nagham.data.canvas.CanvasArtwork
import com.eyadmkv.nagham.data.prefs.Prefs
import com.eyadmkv.nagham.data.settings.LibrarySort
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Installs Nagham's answer once; later calls keep the first one. */
fun installNaghamAppUi() {
    if (installed) return
    AppUi.install(NaghamAppUiHost)
    installed = true
}

private var installed = false

object NaghamAppUiHost : AppUiHost {

    /** Nagham's rows open what they are tapped on; a swipe does not re-queue them. */
    override val swipeToPlayNext: StateFlow<Boolean> = MutableStateFlow(false)

    /** Nagham's library keeps its own order; nothing is pinned to the front. */
    override val pinnedPlaylists: StateFlow<List<String>> = MutableStateFlow(emptyList())

    /** Nagham's own sort preference, in the shared pages' terms. */
    override val librarySort: StateFlow<LibrarySort> = MutableStateFlow(LibrarySort.DEFAULT)

    /** Nagham's downloads live in its own store; the mark is drawn from that, not from here. */
    @Composable
    override fun downloadedIds(): Set<String> = emptySet()

    override suspend fun releaseMotion(album: String, artist: String): CanvasArtwork? = null

    override suspend fun artistMotion(browseId: String, artistName: String): CanvasArtwork? = null
}

/** Nagham's sort preference as the shared pages read it. */
internal fun Prefs.librarySort(): LibrarySort = when (sortOrder) {
    "title" -> LibrarySort.TITLE_ASC
    else -> LibrarySort.DEFAULT
}
