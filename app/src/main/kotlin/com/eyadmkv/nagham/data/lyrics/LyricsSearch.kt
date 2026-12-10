/*
 * Nagham - a music player for Android.
 * Copyright (C) 2026 Eyad Mohammed
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version. See LICENSE.
 *
 * Lifted from BitChord, commit 06b6585, shared/src/jvmSharedMain/kotlin/com/music/bitchord/
 * data/lyrics/LyricsQuery.kt. Modifications: package and comments only; the two functions are
 * BitChord's as they are. Date: 2026-12-10.
 */
package com.eyadmkv.nagham.data.lyrics

/**
 * A YouTube title, as a lyrics database would have indexed it.
 *
 * Every source is asked for a name, and the name this app has is YouTube's, which is not the name
 * anyone catalogued. "Dracula (feat. JENNIE)" is filed by LRCLIB and everyone else as "Dracula",
 * and asked for verbatim it misses all of them - which is exactly how a track ends up answered by
 * whichever source happened to clean the title on its own.
 *
 * What is taken off, and what is deliberately left on: only credits and packaging - who else is on
 * the record, and how the upload was labelled. Those are not part of the recording's name anywhere.
 *
 * Anything that names a different recording stays - "(Remix)", "(Acoustic)", "(Live)",
 * "(Remastered 2011)", "(Sped Up)". Those look like the same kind of bracket and are the opposite:
 * stripping them turns a search for one recording into a search for another, and the lyrics that
 * come back are confidently wrong rather than merely missing. A miss is recoverable; the wrong words
 * scrolling in time with the right song is not.
 */
fun String.forLyricsSearch(): String {
    var name = this
    CREDITS.forEach { pattern -> name = pattern.replace(name, " ") }
    return name.replace(WHITESPACE, " ").trim().trimEnd(',', '-', '–', '—').trim()
        // A title that was *only* packaging is no title at all; better to ask with what we were
        // given than with nothing.
        .ifBlank { trim() }
}

/**
 * Trims " - Topic" off an auto-generated channel name.
 *
 * YouTube's own artist channels for licensed music are named this way, and it reaches the player as
 * the artist on anything played from one.
 */
fun String.artistForLyricsSearch(): String =
    removeSuffix(" - Topic").trim().ifBlank { trim() }

private val WHITESPACE = Regex("""\s+""")

private val CREDITS = listOf(
    // Bracketed credits: (feat. X), [ft. X], (with X).
    Regex("""\s*[(\[]\s*(feat|ft|featuring|with)\b[^)\]]*[)\]]""", RegexOption.IGNORE_CASE),
    // The same, unbracketed and running to the end of the title.
    Regex("""\s+(feat|ft|featuring)\.?\s+.*$""", RegexOption.IGNORE_CASE),
    // How the upload was labelled, not what was recorded.
    Regex(
        """\s*[(\[]\s*(official\s*)?(music\s*)?""" +
            """(video|audio|visuali[sz]er|lyrics?\s*video|lyrics?|m/?v|hd|hq|4k|full\s*song)""" +
            """\s*[)\]]""",
        RegexOption.IGNORE_CASE,
    ),
    Regex("""\s*[(\[]\s*official\s*[)\]]""", RegexOption.IGNORE_CASE),
)
