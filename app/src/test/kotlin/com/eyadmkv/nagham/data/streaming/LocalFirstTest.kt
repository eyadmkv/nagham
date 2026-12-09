package com.eyadmkv.nagham.data.streaming

import com.eyadmkv.nagham.data.model.Track
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class LocalFirstTest {

    private fun track(
        id: Long,
        title: String,
        artist: String,
        durationMs: Long = 200_000L,
    ) = Track(
        id = id,
        title = title,
        artist = artist,
        album = "Album",
        albumId = 1L,
        durationMs = durationMs,
        trackNumber = 1,
        year = 2020,
        path = "/storage/music/$id.mp3",
        relativePath = "Music/$id.mp3",
        dateAdded = 0L,
        size = 1L,
        mimeType = "audio/mpeg",
    )

    private fun song(title: String, artist: String, durationMs: Long = 200_000L) = RemoteSong(
        videoId = "dQw4w9WgXcQ",
        title = title,
        artist = artist,
        album = null,
        durationMs = durationMs,
        thumbnailUrl = null,
    )

    @Test
    fun `a file on the phone wins over the stream`() {
        val local = track(1, "Ya Msafer", "Amr Diab")
        val choice = LocalFirst.choose(song("Ya Msafer", "Amr Diab"), listOf(local))

        assertThat(choice).isInstanceOf(LocalFirst.Playable.Local::class.java)
        assertThat((choice as LocalFirst.Playable.Local).track.id).isEqualTo(1L)
    }

    @Test
    fun `a song with no file is streamed`() {
        val choice = LocalFirst.choose(song("Ya Msafer", "Amr Diab"), listOf(track(1, "Tamally Maak", "Amr Diab")))

        assertThat(choice).isInstanceOf(LocalFirst.Playable.Remote::class.java)
    }

    @Test
    fun `case, punctuation and a bracketed suffix do not hide the match`() {
        val local = track(7, "ya msafer", "amr diab")
        val remote = song("Ya Msafer (Official Video)", "Amr Diab", 205_000L)

        assertThat(LocalFirst.match(remote, listOf(local))?.id).isEqualTo(7L)
    }

    @Test
    fun `duration picks between two copies of the same title`() {
        val short = track(1, "Habibi", "Someone", 180_000L)
        val long = track(2, "Habibi", "Someone", 320_000L)

        assertThat(LocalFirst.match(song("Habibi", "Someone", 322_000L), listOf(short, long))?.id).isEqualTo(2L)
    }

    @Test
    fun `an arabic title matches an arabic title`() {
        val local = track(3, "يا مسافر", "عمرو دياب")
        val remote = song("يا مسافر", "عمرو دياب")

        assertThat(LocalFirst.match(remote, listOf(local))?.id).isEqualTo(3L)
    }
}
