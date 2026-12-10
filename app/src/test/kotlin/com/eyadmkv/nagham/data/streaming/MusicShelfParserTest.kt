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

    /** A song row as the real search page returns it, with the second column spelled out. */
    private fun songRow(vararg runs: String, thumbnail: String = ""): String {
        val second = runs.joinToString(",") { """{"text":"$it"}""" }
        return """{"contents":{"musicShelfRenderer":{"contents":[{"musicResponsiveListItemRenderer":{"flexColumns":[{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Ayez Awsal"}]}}},{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[$second]}}}],"playlistItemData":{"videoId":"CCCCCCCCCCC"}$thumbnail}}]}}}"""
    }

    /** The row that put the word "Song" under a track title on the phone. */
    private val typedRow = songRow(
        "Song", " • ", "Mohamed Ramadan", " • ", "Ayez Awsal", " • ", "3:50",
        thumbnail = ""","thumbnail":{"musicThumbnailRenderer":{"thumbnail":{"thumbnails":[""" +
            """{"url":"https://img.example/x=w60-h60-l90-rj","width":60,"height":60},""" +
            """{"url":"https://img.example/x=w226-h226-l90-rj","width":226,"height":226},""" +
            """{"url":"https://img.example/x=w544-h544-l90-rj","width":544,"height":544}]}}}""",
    )

    @Test
    fun `the result type in front of the artist is not read as the artist`() {
        val song = MusicShelfParser.parse(typedRow).songs.single()

        assertThat(song.artist).isEqualTo("Mohamed Ramadan")
        assertThat(song.album).isEqualTo("Ayez Awsal")
        assertThat(song.durationMs).isEqualTo(230_000L)
    }

    @Test
    fun `an arabic row drops its type label the same way`() {
        val song = MusicShelfParser.parse(songRow("أغنية", " • ", "مريم صالح وموريس لوقا")).songs.single()

        assertThat(song.artist).isEqualTo("مريم صالح وموريس لوقا")
        assertThat(song.album).isNull()
    }

    /**
     * An album page: the header credits the artist once and the rows carry no artist at all.
     * Recorded from a live response for "Oh yeah?".
     */
    private val albumPageWithStrapline = """{"contents":{"twoColumnBrowseResultsRenderer":{"tabs":[{"tabRenderer":{"content":{"sectionListRenderer":{"contents":[{"musicResponsiveHeaderRenderer":{"title":{"runs":[{"text":"Oh yeah?"}]},"straplineTextOne":{"runs":[{"text":"Steve Lacy"}]},"subtitle":{"runs":[{"text":"ألبوم"},{"text":" • "},{"text":"2026"}]}}},{"musicShelfRenderer":{"contents":[{"musicResponsiveListItemRenderer":{"flexColumns":[{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"oh yeah?"}]}}},{"musicResponsiveListItemFlexColumnRenderer":{"text":{}}},{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"52 مليون عملية تشغيل"}]}}}],"playlistItemData":{"videoId":"CCCCCCCCCCC"}}}]}}]}}}}]}}}""".trimIndent()

    @Test
    fun `an album page's artist comes from its header, not from a row`() {
        val page = MusicShelfParser.parse(albumPageWithStrapline)

        assertThat(page.pageArtist).isEqualTo("Steve Lacy")
        assertThat(page.songs.single().artist).isEmpty()
    }

    @Test
    fun `a play count is not read as the album`() {        val english = MusicShelfParser.parse(songRow("Video", " • ", "Owais Raza Qadri", " • ", "10M views")).songs.single()
        val arabic = MusicShelfParser.parse(songRow("فيديو", " • ", "مسلم", " • ", "56 مليون مشاهدة")).songs.single()

        assertThat(english.artist).isEqualTo("Owais Raza Qadri")
        assertThat(english.album).isNull()
        assertThat(arabic.artist).isEqualTo("مسلم")
        assertThat(arabic.album).isNull()
    }

    @Test
    fun `the type label is recognised in the language it comes back in`() {
        assertThat(MusicShelfParser.isTypeLabel("Song")).isTrue()
        assertThat(MusicShelfParser.isTypeLabel(" video ")).isTrue()
        assertThat(MusicShelfParser.isTypeLabel("أغنية")).isTrue()
        assertThat(MusicShelfParser.isTypeLabel("فنان")).isTrue()
        assertThat(MusicShelfParser.isTypeLabel("Amr Diab")).isFalse()
        assertThat(MusicShelfParser.isCountLabel("7.2 مليون مشاهدة")).isTrue()
        assertThat(MusicShelfParser.isCountLabel("113 ألف مشاهدة")).isTrue()
        assertThat(MusicShelfParser.isCountLabel("Nour El Ain")).isFalse()
        assertThat(MusicShelfParser.isCountLabel("106 مليون مشاهد شهريًا")).isTrue()
        assertThat(MusicShelfParser.isCountLabel("12.6M monthly audience")).isTrue()
        // The word YouTube uses for plays, which is the one an album page sends.
        assertThat(MusicShelfParser.isCountLabel("52 مليون عملية تشغيل")).isTrue()
        assertThat(MusicShelfParser.isCountLabel("5.3 مليون عملية تشغيل")).isTrue()
        assertThat(MusicShelfParser.isCountLabel("113 ألف عملية تشغيل")).isTrue()
        // A name that merely contains one of the words is a name, not a count.
        assertThat(MusicShelfParser.isCountLabel("The Interview Show")).isFalse()
        assertThat(MusicShelfParser.isCountLabel("The Interview Show 2024")).isFalse()
        assertThat(MusicShelfParser.isCountLabel("2024 Interview Show")).isFalse()
    }

    /**
     * An album page's track row, as YouTube Music sends it: the title, an empty column where a
     * search row would carry the artist, and the play count after it.
     */
    private val albumTrackRow = """{"contents":{"musicShelfRenderer":{"contents":[{"musicResponsiveListItemRenderer":{"flexColumns":[{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"oh yeah?"}]}}},{"musicResponsiveListItemFlexColumnRenderer":{"text":{}}},{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"52 \u0645\u0644\u064a\u0648\u0646 \u0639\u0645\u0644\u064a\u0629 \u062a\u0634\u063a\u064a\u0644"}]}}}],"fixedColumns":[{"musicResponsiveListItemFixedColumnRenderer":{"text":{"runs":[{"text":"2:51"}]}}}],"playlistItemData":{"videoId":"CCCCCCCCCCC"}}}]}}}""".trimIndent()

    @Test
    fun `an album page's play count never lands in the artist`() {
        val song = MusicShelfParser.parse(albumTrackRow).songs.single()

        assertThat(song.artist).isEmpty()
        assertThat(song.album).isNull()
    }

    @Test
    fun `a name that starts with a number is still the artist`() {
        val song = MusicShelfParser.parse(songRow("2024 Interview Show", " • ", "3:41")).songs.single()

        assertThat(song.artist).isEqualTo("2024 Interview Show")
        assertThat(song.album).isNull()
        assertThat(song.durationMs).isEqualTo(221_000L)
    }

    @Test
    fun `a track that has not started yet still closes the column`() {
        val song = MusicShelfParser.parse(songRow("Amr Diab", " • ", "0:00")).songs.single()

        assertThat(song.artist).isEqualTo("Amr Diab")
        assertThat(song.album).isNull()
        assertThat(song.durationMs).isEqualTo(0L)
    }

    @Test
    fun `a numeric artist name survives the duration check`() {
        val withDuration = MusicShelfParser.parse(songRow("Song", " • ", "311", " • ", "3:41")).songs.single()
        val alone = MusicShelfParser.parse(songRow("311")).songs.single()

        assertThat(withDuration.artist).isEqualTo("311")
        assertThat(withDuration.album).isNull()
        assertThat(withDuration.durationMs).isEqualTo(221_000L)
        assertThat(alone.artist).isEqualTo("311")
    }

    @Test
    fun `an album called Live is an album`() {
        val song = MusicShelfParser.parse(songRow("Amr Diab", " • ", "Live", " • ", "3:41")).songs.single()

        assertThat(song.artist).isEqualTo("Amr Diab")
        assertThat(song.album).isEqualTo("Live")
    }

    @Test
    fun `the largest thumbnail is the one taken`() {
        val song = MusicShelfParser.parse(typedRow).songs.single()

        assertThat(song.thumbnailUrl).isEqualTo("https://img.example/x=w544-h544-l90-rj")
    }

    /**
     * An album page as YouTube Music sends it: the cover is in the header and the track rows carry
     * no thumbnail at all. Recorded from a live response for "Oh yeah?".
     */
    private val albumPageWithHeader = """{"contents":{"twoColumnBrowseResultsRenderer":{"tabs":[{"tabRenderer":{"content":{"sectionListRenderer":{"contents":[{"musicResponsiveHeaderRenderer":{"title":{"runs":[{"text":"Oh yeah?"}]},"thumbnail":{"musicThumbnailRenderer":{"thumbnail":{"thumbnails":[{"url":"https://img.example/cover=w60-h60-l90-rj","width":60,"height":60},{"url":"https://img.example/cover=w544-h544-l90-rj","width":544,"height":544}]}}}}},{"musicShelfRenderer":{"contents":[{"musicResponsiveListItemRenderer":{"flexColumns":[{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"oh yeah?"}]}}},{"musicResponsiveListItemFlexColumnRenderer":{"text":{}}},{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"52 \u0645\u0644\u064a\u0648\u0646 \u0639\u0645\u0644\u064a\u0629 \u062a\u0634\u063a\u064a\u0644"}]}}}],"playlistItemData":{"videoId":"CCCCCCCCCCC"}}}]}}]}}}}]}}}""".trimIndent()

    @Test
    fun `a row with no picture of its own takes the page's cover`() {
        val song = MusicShelfParser.parse(albumPageWithHeader).songs.single()

        assertThat(song.thumbnailUrl).isEqualTo("https://img.example/cover=w544-h544-l90-rj")
    }

    @Test
    fun `a thumbnail smaller than the row is asked for at row size`() {
        assertThat(MusicShelfParser.upscaleThumbnail("https://img.example/x=w60-h60-l90-rj"))
            .isEqualTo("https://img.example/x=w544-h544-l90-rj")
        assertThat(MusicShelfParser.upscaleThumbnail("https://img.example/x=w544-h544-l90-rj", 1200))
            .isEqualTo("https://img.example/x=w1200-h1200-l90-rj")
        assertThat(MusicShelfParser.upscaleThumbnail("https://img.example/hqdefault.jpg"))
            .isEqualTo("https://img.example/hqdefault.jpg")
    }

    @Test
    fun `a row with no thumbnail keeps a null cover`() {
        assertThat(MusicShelfParser.parse(songRow("Amr Diab")).songs.single().thumbnailUrl).isNull()
    }

    /**
     * An album page as the browse endpoint returns it: the rows sit under a musicShelfRenderer in
     * a two-column section list, not under a search tab, and each row carries the release's own id
     * in its play button. A page a search row opens comes back in this shape, so the walker has to
     * read songs out of it or every album page would open empty.
     */
    private val albumPage = """{"contents":{"twoColumnBrowseResultsRenderer":{"secondaryContents":{"sectionListRenderer":{"contents":[{"musicShelfRenderer":{"contents":[{"musicResponsiveListItemRenderer":{"flexColumns":[{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Ya Msafer"}]}}},{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Amr Diab"},{"text":" • "},{"text":"3:41"}]}}}],"overlay":{"musicItemThumbnailOverlayRenderer":{"content":{"musicPlayButtonRenderer":{"playNavigationEndpoint":{"watchEndpoint":{"videoId":"AAAAAAAAAAA"}}}}}},"thumbnail":{"musicThumbnailRenderer":{"thumbnail":{"thumbnails":[{"url":"https://img.example/a.jpg"}]}}}}},{"musicResponsiveListItemRenderer":{"flexColumns":[{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Tamally Maak"}]}}},{"musicResponsiveListItemFlexColumnRenderer":{"text":{"runs":[{"text":"Amr Diab"},{"text":" • "},{"text":"1:02:03"}]}}}],"overlay":{"musicItemThumbnailOverlayRenderer":{"content":{"musicPlayButtonRenderer":{"playNavigationEndpoint":{"watchEndpoint":{"videoId":"BBBBBBBBBBB"}}}}}}}}],"continuations":[{"nextContinuationData":{"continuation":"ALBUM-NEXT"}}]}}]}}}}}""".trimIndent()

    @Test
    fun `an album page reads as songs, not as an empty page`() {
        val page = MusicShelfParser.parse(albumPage)

        assertThat(page.songs).hasSize(2)
        assertThat(page.songs[0].videoId).isEqualTo("AAAAAAAAAAA")
        assertThat(page.songs[0].title).isEqualTo("Ya Msafer")
        assertThat(page.songs[0].durationMs).isEqualTo(221_000L)
        assertThat(page.songs[1].videoId).isEqualTo("BBBBBBBBBBB")
    }

    @Test
    fun `an album page's continuation is kept, so the page can be paged`() {
        assertThat(MusicShelfParser.parse(albumPage).continuation).isEqualTo("ALBUM-NEXT")
    }
}
