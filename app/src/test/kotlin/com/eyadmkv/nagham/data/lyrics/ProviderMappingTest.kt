package com.eyadmkv.nagham.data.lyrics

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The three new providers' response mapping, on the shapes their live APIs actually return. */
@RunWith(RobolectricTestRunner::class)
class ProviderMappingTest {

    private val query = LyricsQuery("كلمة", "فنان", "ألبوم", 214_000)

    @Test
    fun lrcRedTakesTheHitWithTheSameRecording() {
        val hits = JSONObject(
            """
            {"hits":[
              {"isrc":"AAA111","title":"كلمة","artist":"فنان","duration":300},
              {"isrc":"BBB222","title":"كلمة","artist":"فنان","duration":214.4},
              {"isrc":"CCC333","title":"أخرى","artist":"فنان","duration":214}
            ]}
            """.trimIndent(),
        ).getJSONArray("hits")
        assertEquals("BBB222", LrcRedProvider().bestIsrc(hits, query))
    }

    @Test
    fun lrcRedFallsBackToTheSameTitleAndArtist() {
        val hits = JSONObject(
            """{"hits":[{"isrc":"AAA111","title":"كلمة","artist":"فنان","duration":0}]}""",
        ).getJSONArray("hits")
        assertEquals("AAA111", LrcRedProvider().bestIsrc(hits, query))
    }

    @Test
    fun lrcRedRefusesAHitForAnotherSong() {
        val hits = JSONObject(
            """{"hits":[{"isrc":"CCC333","title":"أخرى","artist":"فنان","duration":214}]}""",
        ).getJSONArray("hits")
        assertNull(LrcRedProvider().bestIsrc(hits, query))
    }

    @Test
    fun megalobizTakesTheClosestDurationAndKeepsItsPage() {
        val results = JSONObject(
            """
            {"results":[
              {"id":1,"title":"كلمة","artist":"فنان","duration":300,"duration_diff":86,"url":"https://megalobiz.com/1"},
              {"id":2,"title":"كلمة","artist":"فنان","duration":214,"duration_diff":0,"url":"https://megalobiz.com/2"}
            ]}
            """.trimIndent(),
        ).getJSONArray("results")
        val hit = MegalobizProvider().pickHit(results, query.durationMs)
        assertEquals(2L, hit?.id)
        assertEquals("https://megalobiz.com/2", hit?.pageUrl)
    }

    @Test
    fun megalobizIgnoresAHitTooFarFromTheFile() {
        val results = JSONObject(
            """{"results":[{"id":9,"title":"كلمة","artist":"فنان","duration":300,"duration_diff":0}]}""",
        ).getJSONArray("results")
        assertNull(MegalobizProvider().pickHit(results, query.durationMs))
    }

    @Test
    fun betterLyricsTtmlKeepsWordTimingsAndTheSource() {
        val ttml = """
            <tt xmlns="http://www.w3.org/ns/ttml" xmlns:itunes="http://music.apple.com/lyric-ttml">
              <body><div>
                <p begin="00:00:12.000" end="00:00:15.000">
                  <span begin="00:00:12.000" end="00:00:13.400">كلمة</span>
                  <span begin="00:00:13.400" end="00:00:15.000">تانية</span>
                </p>
                <p begin="00:00:15.000" end="00:00:18.000"><span begin="00:00:15.000" end="00:00:18.000">تالتة</span></p>
              </div></body>
            </tt>
        """.trimIndent()
        val lyrics = TtmlParser.parse(ttml, LyricsSource.BetterLyrics)
        assertEquals(LyricsSource.BetterLyrics, lyrics?.source)
        assertEquals(2, lyrics?.lines?.size)
        assertEquals(2, lyrics?.lines?.first()?.words?.size)
        assertEquals("تانية", lyrics?.lines?.first()?.words?.last()?.text)
    }

    @Test
    fun aStubOrTheWrongRecordingIsRejected() {
        fun sheet(vararg starts: Long) = Lyrics(
            LyricsSource.LrcRed,
            starts.map { LyricLine(it, it + 2_000, "سطر") },
        )
        assertFalse(matchesRecording(sheet(1_000, 2_000, 3_000), 214_000))
        assertTrue(matchesRecording(sheet(1_000, 2_000, 3_000, 4_000), 214_000))
        assertFalse(matchesRecording(sheet(1_000, 2_000, 3_000, 240_000), 214_000))
        assertTrue(matchesRecording(sheet(1_000, 2_000, 3_000, 218_000), 214_000))
    }
}
