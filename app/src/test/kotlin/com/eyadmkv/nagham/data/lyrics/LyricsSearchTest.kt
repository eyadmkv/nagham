/*
 * Nagham - a music player for Android.
 * Copyright (C) 2026 Eyad Mohammed
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version. See LICENSE.
 *
 * Written for Nagham on 2026-12-10, against BitChord's LyricsQuery.kt (commit 06b6585) and
 * LrcLib.kt's search selection, which this pins.
 */
package com.eyadmkv.nagham.data.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LyricsSearchTest {

    @Test
    fun aYouTubeTitleKeepsTheSongAndDropsTheCreditsAndThePackaging() {
        assertEquals(
            "Laken Ehsasi",
            "Laken Ehsasi (feat. Nayer Nagui) (Official Video)".forLyricsSearch(),
        )
        assertEquals("Dracula", "Dracula (feat. JENNIE)".forLyricsSearch())
        assertEquals("Ahwak", "Ahwak [Lyrics Video]".forLyricsSearch())
        // A dash-labelled upload keeps its label: BitChord's cleaning takes packaging only in
        // brackets. Left as it is, because this is their function and changing it changes what
        // every source is asked for.
        assertEquals("Ya Msafer - Official Audio", "Ya Msafer - Official Audio".forLyricsSearch())
    }

    @Test
    fun aBracketThatNamesAnotherRecordingStays() {
        assertEquals("Ahwak (Remix)", "Ahwak (Remix)".forLyricsSearch())
        assertEquals("Ahwak (Live)", "Ahwak (Live)".forLyricsSearch())
        assertEquals("Ahwak (Remastered 2011)", "Ahwak (Remastered 2011)".forLyricsSearch())
    }

    @Test
    fun anArabicTitleWithTheLatinNameBesideItIsLeftAlone() {
        val title = "ناير ناجي (Nayer Nagui)"
        assertEquals(title, title.forLyricsSearch())
    }

    @Test
    fun theTopicChannelSuffixIsTrimmedFromTheArtist() {
        assertEquals("Cairokee", "Cairokee - Topic".artistForLyricsSearch())
        assertEquals("ناجي", "ناجي".artistForLyricsSearch())
    }

    @Test
    fun theSearchTakesTheHitClosestInLength() {
        val body = """
            [
              {"duration": 500.0, "syncedLyrics": "[00:01.00]wrong edit"},
              {"duration": 303.0, "syncedLyrics": "[00:01.00]right recording"},
              {"duration": 219.0, "syncedLyrics": "[00:01.00]another song"}
            ]
        """.trimIndent()
        assertEquals("[00:01.00]right recording", LrclibProvider.bestSynced(body, 319))
    }

    @Test
    fun aHitWithNoTimingsIsNotTaken() {
        val body = """[{"duration": 319.0, "syncedLyrics": "", "plainLyrics": "words"}]"""
        assertNull(LrclibProvider.bestSynced(body, 319))
    }

    @Test
    fun aResponseThatIsNotAListIsAMiss() {
        assertNull(LrclibProvider.bestSynced("""{"message":"not found"}""", 319))
    }
}
