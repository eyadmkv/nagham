package com.eyadmkv.nagham.data.streaming

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * A trimmed copy of a real search response shape: one song shelf, two rows, one continuation.
 * The point of the test is that the walker does not depend on the exact nesting, so a renamed
 * wrapper does not silently empty the page.
 */
class MusicShelfParserTest {

    private val response = """{"contents": {"tabbedSearchResultsRenderer": {"tabs": [{"tabRenderer": {"content": {"sectionListRenderer": {"contents": [{"musicShelfRenderer": {"contents": [{"musicResponsiveListItemRenderer": {"flexColumns": [{"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Ya Msafer"}]}}}, {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Amr Diab"}, {"text": " • "}, {"text": "Nour El Ain"}, {"text": " • "}, {"text": "3:41"}]}}}], "playlistItemData": {"videoId": "AAAAAAAAAAA"}, "thumbnail": {"musicThumbnailRenderer": {"thumbnail": {"thumbnails": [{"url": "https://img.example/1.jpg"}]}}}}}, {"musicResponsiveListItemRenderer": {"flexColumns": [{"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Tamally Maak"}]}}}, {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Amr Diab"}, {"text": " • "}, {"text": "1:02:03"}]}}}], "overlay": {"musicItemThumbnailOverlayRenderer": {"content": {"musicPlayButtonRenderer": {"playNavigationEndpoint": {"watchEndpoint": {"videoId": "BBBBBBBBBBB"}}}}}}}}], "continuations": [{"nextContinuationData": {"continuation": "NEXT-TOKEN"}}]}}]}}}}]}}}""".trimIndent()

    @Test
    fun `every song row is read, in order, with its artist and album`() {
        val page = MusicShelfParser.parse(response)

        assertThat(page.songs).hasSize(2)
        assertThat(page.songs[0].videoId).isEqualTo("AAAAAAAAAAA")
        assertThat(page.songs[0].title).isEqualTo("Ya Msafer")
        assertThat(page.songs[0].artist).isEqualTo("Amr Diab")
        assertThat(page.songs[0].album).isEqualTo("Nour El Ain")
        assertThat(page.songs[0].durationMs).isEqualTo(221_000L)
        assertThat(page.songs[0].thumbnailUrl).isEqualTo("https://img.example/1.jpg")
    }

    @Test
    fun `a row whose video id lives in the play button is still read`() {
        val page = MusicShelfParser.parse(response)

        assertThat(page.songs[1].videoId).isEqualTo("BBBBBBBBBBB")
        assertThat(page.songs[1].durationMs).isEqualTo(3_723_000L)
        assertThat(page.songs[1].album).isNull()
    }

    @Test
    fun `the continuation token is kept`() {
        assertThat(MusicShelfParser.parse(response).continuation).isEqualTo("NEXT-TOKEN")
    }

    @Test
    fun `a broken body is an empty page, not a crash`() {
        assertThat(MusicShelfParser.parse("<html>nope</html>").songs).isEmpty()
    }

    @Test
    fun `durations parse in both shapes and reject text`() {
        assertThat(MusicShelfParser.duration("3:41")).isEqualTo(221_000L)
        assertThat(MusicShelfParser.duration("1:02:03")).isEqualTo(3_723_000L)
        assertThat(MusicShelfParser.duration("Album")).isNull()
    }

    /**
     * A browse row: an artist, with the id in the row's own navigation endpoint and the kind
     * only implied by the id's prefix. The subtitle is deliberately localised, because that is
     * what the phone receives and it is not a thing to branch on.
     */
    private val browseResponse = """{"contents": {"tabbedSearchResultsRenderer": {"tabs": [{"tabRenderer": {"content": {"sectionListRenderer": {"contents": [{"musicShelfRenderer": {"contents": [
        {"musicResponsiveListItemRenderer": {"flexColumns": [{"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Amr Diab"}]}}}, {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "\u0641\u0646\u0627\u0646"}]}}}], "navigationEndpoint": {"browseEndpoint": {"browseId": "UC7L2N3jR2ABCDEF"}}, "thumbnail": {"musicThumbnailRenderer": {"thumbnail": {"thumbnails": [{"url": "https://img.example/artist.jpg"}]}}}}},
        {"musicResponsiveListItemRenderer": {"flexColumns": [{"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Nour El Ain"}]}}}, {"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "Album"}]}}}], "overlay": {"musicItemThumbnailOverlayRenderer": {"content": {"musicPlayButtonRenderer": {"playNavigationEndpoint": {"browseEndpoint": {"browseId": "MPREb_abcdefg"}}}}}}}},
        {"musicResponsiveListItemRenderer": {"flexColumns": [{"musicResponsiveListItemFlexColumnRenderer": {"text": {"runs": [{"text": "A heading with nothing behind it"}]}}}]}}
    ]}}]}}}}]}}}""".trimIndent()

    @Test
    fun `an artist row is kept as a browse row instead of being dropped`() {
        val page = MusicShelfParser.parse(browseResponse)

        assertThat(page.songs).isEmpty()
        assertThat(page.browse).hasSize(2)
        assertThat(page.browse[0].id).isEqualTo("UC7L2N3jR2ABCDEF")
        assertThat(page.browse[0].title).isEqualTo("Amr Diab")
        assertThat(page.browse[0].subtitle).isEqualTo("\u0641\u0646\u0627\u0646")
        assertThat(page.browse[0].thumbnailUrl).isEqualTo("https://img.example/artist.jpg")
    }

    @Test
    fun `the kind comes from the id prefix, not from the localised subtitle`() {
        val page = MusicShelfParser.parse(browseResponse)

        assertThat(page.browse[0].kind).isEqualTo(BrowseKind.ARTIST)
        assertThat(page.browse[1].id).isEqualTo("MPREb_abcdefg")
        assertThat(page.browse[1].kind).isEqualTo(BrowseKind.ALBUM)
    }

    @Test
    fun `a row with no video id and no browse id is dropped, not guessed at`() {
        val page = MusicShelfParser.parse(browseResponse)

        assertThat(page.browse.map { it.title }).doesNotContain("A heading with nothing behind it")
    }
}
