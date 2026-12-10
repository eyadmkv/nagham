package com.eyadmkv.nagham.ui.screens

import com.eyadmkv.nagham.data.streaming.RemoteSong
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * An album page sends no per-track artist: its rows carry a title, an empty column and a play
 * count. The row falls back to the page's artist, and the player has to receive the same value,
 * because the capsule's second line is the player's own artist field.
 */
class SongsWithPageArtistTest {

    private fun song(artist: String) = RemoteSong(
        videoId = "v1",
        title = "oh yeah?",
        artist = artist,
        album = null,
        durationMs = 200_000,
        thumbnailUrl = null,
    )

    @Test
    fun emptyArtistTakesThePages() {
        val out = songsWithPageArtist(listOf(song("")), "Steve Lacy")
        assertEquals("Steve Lacy", out.single().artist)
    }

    @Test
    fun aTracksOwnCreditIsKept() {
        val out = songsWithPageArtist(listOf(song("SZA")), "Steve Lacy")
        assertEquals("SZA", out.single().artist)
    }

    @Test
    fun aPageWithNoArtistChangesNothing() {
        val out = songsWithPageArtist(listOf(song("")), null)
        assertEquals("", out.single().artist)
    }

    @Test
    fun theRestOfTheSongIsUntouched() {
        val out = songsWithPageArtist(listOf(song("")), "Steve Lacy")
        assertEquals("v1", out.single().videoId)
        assertEquals("oh yeah?", out.single().title)
        assertEquals(200_000L, out.single().durationMs)
    }
}
