package com.eyadmkv.nagham.data

import com.eyadmkv.nagham.ui.S

import com.eyadmkv.nagham.ui.screens.Credit
import com.eyadmkv.nagham.ui.screens.CreditGroup

/**
 * Everything Nagham stands on, with the licence it is used under. The lyrics sources carry their
 * conditions: the four that are wired ask for a link back, and the three that cannot serve a local
 * file are listed with the reason rather than left out (docs/specs/lyrics-providers.md).
 */
object Credits {

    /** Getters, not vals: the labels come from the current locale. */
    val groups: List<CreditGroup> get() = listOf(
        CreditGroup(
            title = S.s127,
            items = listOf(
                Credit("Jetpack Compose", S.s258, "Apache-2.0", "developer.android.com/jetpack/compose"),
                Credit("Media3 / ExoPlayer", S.s153, "Apache-2.0", "developer.android.com/media/media3"),
                Credit("Coil", S.s148, "Apache-2.0", "coil-kt.github.io/coil"),
                Credit("Room", S.s196, "Apache-2.0", "developer.android.com/jetpack/androidx/releases/room"),
                Credit("DataStore", S.s170, "Apache-2.0", "developer.android.com/jetpack/androidx/releases/datastore"),
                Credit("Navigation Compose", S.s099, "Apache-2.0", "developer.android.com/jetpack/androidx/releases/navigation"),
                Credit("Kotlin Coroutines", S.s112, "Apache-2.0", "github.com/Kotlin/kotlinx.coroutines"),
                // GPL-3.0: whoever receives a build must be able to get this library's source at
                // the version we pinned, so the note names the version (docs/RELEASING.md).
                Credit("InnerTubeX", S.t_stream_note, "GPL-3.0", "github.com/MetrolistGroup/innertubex"),
                // Their queue and auto-skip rules, adapted file by file: each adapted file keeps
                // their header and says "modified for Nagham". The note names the commit we read.
                Credit("Metrolist", S.t_metrolist_note, "GPL-3.0", "github.com/MetrolistGroup/Metrolist"),
                // The player and the screens that come with it were copied out whole rather than
                // adapted: Now Playing, the lyrics pane, the queue sheet, the audio output sheet
                // and the song menu. Their composable bodies are unmodified, so the credit names
                // the commit the copy was taken from.
                Credit("BitChord", S.t_bitchord_note, "GPL-3.0", "github.com/kushagrasinghx/BitChord"),
            ),
        ),
        CreditGroup(
            title = S.s104,
            items = listOf(
                Credit("Cairo", S.s172, "OFL-1.1", "fonts.google.com/specimen/Cairo"),
            ),
        ),
        CreditGroup(
            title = S.s234,
            items = listOf(
                Credit("LRCLIB", S.s206, S.s225, "lrclib.net"),
                Credit("lrc.red", S.s207, S.s226, "lrc.red"),
                Credit("Megalobiz", S.s240, S.s071, "megalobiz.com"),
                Credit("Better Lyrics", S.s204, S.s226, "betterlyrics.org"),
                Credit("Unison", S.s219, "—", "unison.boidu.dev", dimmed = true),
                Credit("SimpMusic", S.s219, "—", "simpmusic.org", dimmed = true),
                Credit("LyricsPlus", S.s218, "—", null, dimmed = true),
            ),
        ),
    )

    val count: Int get() = groups.sumOf { it.items.size }
}
