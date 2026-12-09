/*
 * Written for Nagham on 2026-12-10. Covers the lifted player model in data/player/Song.kt
 * (lifted from BitChord, commit 06b6585, GPL-3.0) and the seam in SongAdapter.kt.
 */
package com.eyadmkv.nagham.data.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SongTest {

    private fun song(
        videoId: String = "abc123",
        title: String = "Night Drive",
        artist: String = "Someone",
        thumbnailUrl: String? = null,
        durationText: String? = null,
        localUri: String? = null,
    ) = Song(
        videoId = videoId,
        title = title,
        artist = artist,
        thumbnailUrl = thumbnailUrl,
        durationText = durationText,
        localUri = localUri,
    )

    // ---- the seam: a file and a stream are told apart by the id, and only by it ----

    @Test
    fun localTrackCarriesAPrefixedVideoId() {
        assertEquals("local:42", SongAdapter.LOCAL_PREFIX + 42L)
        assertEquals("content://media/external/audio/media/42", SongAdapter.localMediaUri(42L))
    }

    @Test
    fun trackIdIsTheMediaStoreIdForAFileAndNullForAStream() {
        assertEquals(42L, SongAdapter.trackId(song(videoId = "local:42", localUri = "content://media/external/audio/media/42")))
        assertNull(SongAdapter.trackId(song(videoId = "abc123")))
        assertNull("a malformed local id must not throw", SongAdapter.trackId(song(videoId = "local:")))
    }

    @Test
    fun mediaIdIsWhatTheQueueKeysOn() {
        assertEquals("42", SongAdapter.mediaId(song(videoId = "local:42")))
        assertEquals("abc123", SongAdapter.mediaId(song(videoId = "abc123")))
    }

    @Test
    fun isLocalFollowsThePrefixOnly() {
        assertTrue(SongAdapter.isLocal(song(videoId = "local:7")))
        assertFalse(SongAdapter.isLocal(song(videoId = "7")))
    }

    // ---- duration: the display string and the milliseconds are one value, both ways ----

    @Test
    fun durationTextFormatsMinutesAndHours() {
        assertNull(SongAdapter.durationText(0L))
        assertNull(SongAdapter.durationText(-1L))
        assertEquals("0:45", SongAdapter.durationText(45_000L))
        assertEquals("3:05", SongAdapter.durationText(185_000L))
        assertEquals("59:59", SongAdapter.durationText(3_599_000L))
        assertEquals("1:00:00", SongAdapter.durationText(3_600_000L))
        assertEquals("1:02:05", SongAdapter.durationText(3_725_000L))
    }

    @Test
    fun durationTextRoundTripsBackToMillis() {
        for (ms in listOf(45_000L, 185_000L, 3_599_000L, 3_600_000L, 3_725_000L)) {
            assertEquals(ms, SongAdapter.durationText(ms).durationMillis())
        }
    }

    @Test
    fun durationMillisReadsWhatTheSourcesState() {
        assertEquals(185_000L, "3:05".durationMillis())
        assertEquals(3_725_000L, "1:02:05".durationMillis())
        assertEquals(0L, (null as String?).durationMillis())
        assertEquals(0L, "".durationMillis())
        assertEquals(0L, "not a duration".durationMillis())
        assertEquals(0L, "3:xx".durationMillis())
    }

    @Test
    fun aSongReportsItsOwnDuration() {
        assertEquals(185_000L, song(durationText = "3:05").durationMillis())
        assertEquals(0L, song(durationText = null).durationMillis())
    }

    // ---- artwork: YouTube resizes from the url, a content:// uri is left alone ----

    @Test
    fun youtubeArtworkIsResizedUpToThePlayer() {
        val small = "https://i.ytimg.com/vi/abc123/w60-h60.jpg"
        assertEquals(
            "https://i.ytimg.com/vi/abc123/w1200-h1200.jpg",
            song(thumbnailUrl = small).artworkAt(PLAYER_ART_PX),
        )
        assertEquals(
            "https://i.ytimg.com/vi/abc123/w160-h160.jpg",
            song(thumbnailUrl = small).artworkAt(ROW_ART_PX),
        )
    }

    @Test
    fun localArtworkIsReturnedUnchanged() {
        val uri = "content://media/external/audio/albumart/9"
        assertEquals(uri, song(thumbnailUrl = uri, localUri = "content://media/external/audio/media/9").artworkAt(PLAYER_ART_PX))
    }

    @Test
    fun noArtworkIsNullAtEverySize() {
        assertNull(song(thumbnailUrl = null).artworkAt(PLAYER_ART_PX))
        assertNull((null as String?).artworkAt(PLAYER_ART_PX))
    }

    // ---- identity: title and credit, because an id does not survive the local/stream boundary ----

    @Test
    fun theSameRecordingMatchesAcrossSources() {
        val file = song(videoId = "local:42", title = "Night Drive", artist = "Someone")
        val stream = song(videoId = "abc123", title = "Night Drive", artist = "Someone")
        assertTrue(file.isSameTrackAs(stream))
        assertTrue(stream.isSameTrackAs(file))
    }

    @Test
    fun adifferentCreditOrTitleDoesNotMatch() {
        val playing = song(title = "Night Drive", artist = "Someone")
        assertFalse(playing.isSameTrackAs(song(title = "Night Drive", artist = "Someone Else")))
        assertFalse(playing.isSameTrackAs(song(title = "Day Drive", artist = "Someone")))
        assertFalse(playing.isSameTrackAs(null))
    }
}
