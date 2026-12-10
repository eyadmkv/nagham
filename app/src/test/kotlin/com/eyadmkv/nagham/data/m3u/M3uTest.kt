package com.eyadmkv.nagham.data.m3u

import com.eyadmkv.nagham.data.model.Track
import org.junit.Assert.assertEquals
import org.junit.Test

class M3uTest {

    private fun track(id: Long, title: String, artist: String, path: String, ms: Long) = Track(
        id = id,
        title = title,
        artist = artist,
        album = "ألبوم",
        albumId = 1,
        durationMs = ms,
        trackNumber = 1,
        year = 2021,
        path = path,
        relativePath = "Music/",
        dateAdded = 0,
        size = 1,
        mimeType = "audio/flac",
    )

    @Test
    fun writesExtendedM3u() {
        val text = M3u.write(listOf(track(1, "مزيكا وخوف", "لِخفة", "/sdcard/Music/a.flac", 326_000)))
        assertEquals("#EXTM3U", text.lines().first())
        assertEquals("#EXTINF:326,لِخفة - مزيكا وخوف", text.lines()[1])
        assertEquals("/sdcard/Music/a.flac", text.lines()[2])
    }

    @Test
    fun readsPathsAndTitles() {
        val file = "#EXTM3U\r\n#EXTINF:200,عمرو دياب - سهران\r\n/sdcard/Music/s.mp3\r\n\r\n/sdcard/Music/t.mp3\r\n"
        assertEquals(listOf("/sdcard/Music/s.mp3", "/sdcard/Music/t.mp3"), M3u.read(file))
        assertEquals(listOf("عمرو دياب - سهران"), M3u.titles(file))
    }

    @Test
    fun aRelativeEntryKeepsTheTitleBesideIt() {
        // What another player writes: a path that means nothing here, and the name above it.
        val file = "#EXTM3U\n#EXTINF:200,عمرو دياب - سهران\nسهران.mp3\n#EXTINF:180,Someone - Else\nElse.mp3\n"
        assertEquals(
            listOf(
                "سهران.mp3" to "عمرو دياب - سهران",
                "Else.mp3" to "Someone - Else",
            ),
            M3u.readWithTitles(file),
        )
    }

    @Test
    fun roundTrips() {
        val tracks = listOf(
            track(1, "أ", "ب", "/x/a.flac", 60_000),
            track(2, "ج", "د", "/x/b.flac", 90_000),
        )
        val text = M3u.write(tracks)
        assertEquals(tracks.map { it.path }, M3u.read(text))
        assertEquals(tracks.map { "${it.artist} - ${it.title}" }, M3u.titles(text))
    }
}
