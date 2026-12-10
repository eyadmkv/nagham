package com.eyadmkv.nagham.data.canvas

import com.eyadmkv.nagham.data.streaming.BrowseKind
import com.eyadmkv.nagham.data.streaming.RemoteBrowse
import com.eyadmkv.nagham.data.streaming.RemotePage
import com.eyadmkv.nagham.data.streaming.RemoteSection
import com.eyadmkv.nagham.data.streaming.RemoteSong
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The proof that an Apple artist is the YouTube artist meant, and the clip read out of Apple's
 * page. Both are the guard that keeps a wrong face off an artist header, so they are checked
 * without a network: the lookups themselves are one request each and cannot be run here.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppleCatalogueTest {

    @Test
    fun aNameIsComparedWithoutCasePunctuationOrAccents() {
        assertEquals(AppleCatalogue.matchKey("KR\$NA"), AppleCatalogue.matchKey("Krsna"))
        assertEquals(AppleCatalogue.matchKey("Beyonce"), AppleCatalogue.matchKey("Beyonce"))
        assertEquals(
            AppleCatalogue.matchKey("Beyonce"),
            AppleCatalogue.matchKey("BEYONC\u00c9"),
        )
        assertEquals(AppleCatalogue.matchKey("  "), "")
    }

    @Test
    fun aTitleIsComparedWithoutApplesSuffixesOrFeatures() {
        assertEquals(AppleCatalogue.titleKey("Nights - Single"), AppleCatalogue.titleKey("Nights"))
        assertEquals(AppleCatalogue.titleKey("Nights (feat. Someone)"), AppleCatalogue.titleKey("Nights"))
        assertEquals(AppleCatalogue.titleKey("Nights [Live]"), AppleCatalogue.titleKey("Nights"))
    }

    @Test
    fun tooShortATitleProvesNothing() {
        // "War", "Intro" and "Home" match half of Apple's catalogue; they are not evidence.
        assertNull(AppleCatalogue.titleKey("War"))
        assertNull(AppleCatalogue.titleKey("EP"))
        assertTrue(AppleCatalogue.keys(listOf("War", "Nights")).size == 1)
    }

    @Test
    fun theCatalogueIsThePagesSongsAndItsOwnReleases() {
        val page = RemotePage(
            songs = listOf(RemoteSong("v1", "Nights", "Artist", null, 1000, null)),
            sections = listOf(
                RemoteSection(
                    "Albums",
                    listOf(
                        RemoteBrowse("MPREb_1", "Blonde", "Album", null, BrowseKind.ALBUM),
                        RemoteBrowse("UC_other", "Someone Else", "Artist", null, BrowseKind.ARTIST),
                        RemoteBrowse("VL_list", "A Playlist", "Playlist", null, BrowseKind.PLAYLIST),
                    ),
                ),
            ),
        )
        assertEquals(listOf("Nights", "Blonde"), AppleCatalogue.titlesOf(page))
    }

    @Test
    fun theClipIsReadOutOfApplesOwnPageData() {
        val html = """
            <html><head></head><body>
            <script id="serialized-server-data" type="application/json">
            {"data":[{"artistLogo":{"dictionary":{}},"videoArtwork":{"dictionary":{
              "motionArtistSquare1x1":{"video":"https://example.test/clip.m3u8"}}}}]}</script>
            </body></html>
        """.trimIndent()
        // Step by step, so a failure names the step rather than the whole chain.
        val marker = html.indexOf("id=\"serialized-server-data\"")
        val start = html.indexOf('>', marker) + 1
        val end = html.indexOf("</script>", start)
        assertTrue("marker=$marker start=$start end=$end", marker >= 0 && start > 0 && end > start)
        val body = html.substring(start, end).trim()
        assertTrue("body=[$body]", body.startsWith("{"))
        // Parsed here uncaught: if the platform's JSONObject rejects this text, its own message is
        // the answer rather than a bare null from pageData.
        val parsed = org.json.JSONObject("{\"d\":" + body + "}")
        assertTrue("d missing", parsed.has("d"))
        val data = AppleCatalogue.pageData(html)
        assertNotNull("pageData found no embedded page data", data)
        val header = AppleCatalogue.findHeader(data)
        assertNotNull("findHeader found no artist header", header)
        assertEquals(
            "https://example.test/clip.m3u8",
            header?.optJSONObject("videoArtwork")
                ?.optJSONObject("dictionary")
                ?.optJSONObject("motionArtistSquare1x1")
                ?.optString("video"),
        )
        assertEquals("https://example.test/clip.m3u8", AppleArtistArtRepository.clipOf(html))
    }

    @Test
    fun aPageWithoutTheKeySaysNoClipRatherThanGuessing() {
        val html = """
            <html><body><script id="serialized-server-data" type="application/json">
            {"data":[{"artistLogo":{"dictionary":{}}}]}</script></body></html>
        """.trimIndent()
        assertNull(AppleArtistArtRepository.clipOf(html))
        assertNull(AppleArtistArtRepository.clipOf("<html><body>nothing here</body></html>"))
    }
}
