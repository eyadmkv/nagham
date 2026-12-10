package com.eyadmkv.nagham.data.streaming

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * Reads songs out of a YouTube Music search or browse response.
 *
 * The response is a tree of renderers that changes shape between endpoints, and the library hands
 * it over as JSON rather than as typed models. So instead of pinning one path, this walks the whole
 * tree and takes every song row it finds, in order: the same code reads a search page, a search
 * continuation and an artist page.
 *
 * Kept apart from the network client so it can be tested against a recorded response.
 */
object MusicShelfParser {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    fun parse(body: String): RemotePage {
        val root = runCatching { json.parseToJsonElement(body) as? JsonObject }.getOrNull()
            ?: return RemotePage(emptyList())
        val songs = LinkedHashMap<String, RemoteSong>()
        val browse = LinkedHashMap<String, RemoteBrowse>()
        val sections = LinkedHashMap<String, RemoteSection>()
        var continuation: String? = null

        fun walk(element: JsonElement?) {
            when (element) {
                is JsonArray -> element.forEach { walk(it) }
                is JsonObject -> {
                    // A page's shelves are their own renderer, with the title above them in the
                    // header rather than in the rows. Read here so a page that is nothing but
                    // shelves still comes back with something to draw.
                    val carousel = element["musicCarouselShelfRenderer"]
                    if (carousel is JsonObject) {
                        carouselSection(carousel)?.let { sections[it.title] = it }
                    }
                    val row = element["musicResponsiveListItemRenderer"]
                    if (row is JsonObject) {
                        // A row is either something that plays (it carries a video id) or
                        // something that opens (it carries a browse id). Reading only the
                        // first kind is why an artist could be found and then never remembered.
                        val song = songRow(row)
                        if (song != null) songs[song.videoId] = song
                        else browseRow(row)?.let { browse[it.id] = it }
                    }
                    if (continuation == null) {
                        // Search pages carry the token under continuationCommand, older browse
                        // pages under nextContinuationData; both mean "there is another page".
                        val command = element["continuationCommand"] as? JsonObject
                        val legacy = element["nextContinuationData"] as? JsonObject
                        continuation = (command?.get("token") as? JsonPrimitive)?.contentOrNull
                            ?: (legacy?.get("continuation") as? JsonPrimitive)?.contentOrNull
                    }
                    element.forEach { (key, value) ->
                        if (key != "musicResponsiveListItemRenderer") walk(value)
                    }
                }
                else -> Unit
            }
        }

        walk(root)
        // An artist page keeps its numbers and its own words in the header, not in a row; an album
        // page keeps the artist it credits there too, and states it on no row at all, and keeps its
        // cover there because its rows carry none.
        val header = pageHeader(root)
        // A row with no picture of its own takes the page's. An album page sends ten track rows
        // with no thumbnail between them and one cover in the header, so a track played from there
        // reached the player with nothing to draw and the player and mini player fell back to the
        // placeholder while the page above them showed the cover. BitChord hands the row the
        // page's art; this does the same.
        val pageArt = header?.let { bestThumbnail(it) }
        return RemotePage(
            songs = songs.values.map { song ->
                if (song.thumbnailUrl.isNullOrBlank() && pageArt != null) {
                    song.copy(thumbnailUrl = pageArt)
                } else {
                    song
                }
            },
            continuation = continuation,
            browse = browse.values.toList(),
            sections = sections.values.toList(),
            subscriberText = header?.let { subscriberCount(it) },
            listenersText = header?.let { runsText(it["monthlyListenerCount"]) },
            description = header?.let { runsText(it["description"]) },
            pageArtist = header?.let { runsText(it["straplineTextOne"]) },
        )
    }

    /**
     * The browse half of a row: title, its own second line, its thumbnail and its id.
     * Returns null for a song row, a heading, or anything without a browse endpoint.
     */
    private fun browseRow(row: JsonObject): RemoteBrowse? {
        val columns = row["flexColumns"] as? JsonArray ?: return null
        val texts = columns.mapNotNull { column ->
            val renderer = (column as? JsonObject)?.get("musicResponsiveListItemFlexColumnRenderer") as? JsonObject
            val runs = ((renderer?.get("text") as? JsonObject)?.get("runs")) as? JsonArray
            runs?.joinToString("") { run ->
                ((run as? JsonObject)?.get("text") as? JsonPrimitive)?.contentOrNull.orEmpty()
            }
        }
        val title = texts.firstOrNull()?.trim().orEmpty()
        if (title.isEmpty()) return null
        val id = row.text(
            "navigationEndpoint", "browseEndpoint", "browseId",
        ) ?: row.text(
            "overlay", "musicItemThumbnailOverlayRenderer", "content", "musicPlayButtonRenderer",
            "playNavigationEndpoint", "browseEndpoint", "browseId",
        ) ?: return null
        val thumbnail = bestThumbnail(row)
        return RemoteBrowse(
            id = id,
            title = title,
            subtitle = texts.getOrNull(1)?.trim().orEmpty(),
            thumbnailUrl = thumbnail,
            kind = kindOf(id),
        )
    }

    /**
     * What a browse id points at, read from the id itself rather than from the subtitle:
     * the subtitle is localised, so a phone set to Arabic says "فنان" where the same row in
     * English says "Artist", and neither is a stable thing to branch on.
     */
    private fun kindOf(id: String): BrowseKind = when {
        id.startsWith("UC") -> BrowseKind.ARTIST
        id.startsWith("MPRE") -> BrowseKind.ALBUM
        id.startsWith("VL") || id.startsWith("PL") -> BrowseKind.PLAYLIST
        else -> BrowseKind.OTHER
    }

    private fun songRow(row: JsonObject): RemoteSong? {
        val columns = row["flexColumns"] as? JsonArray ?: return null
        val texts = columns.mapNotNull { column ->
            val renderer = (column as? JsonObject)?.get("musicResponsiveListItemFlexColumnRenderer") as? JsonObject
            val runs = ((renderer?.get("text") as? JsonObject)?.get("runs")) as? JsonArray
            runs?.joinToString("") { run ->
                ((run as? JsonObject)?.get("text") as? JsonPrimitive)?.contentOrNull.orEmpty()
            }
        }

        val title = texts.firstOrNull()?.trim().orEmpty()
        if (title.isEmpty()) return null

        val parts = texts.getOrNull(1).orEmpty().split("•").map { it.trim() }.filter { it.isNotEmpty() }
        // A duration is the "3:41" that closes the column, and only that: a bare number parses as
        // seconds, and an artist can be called "311". Recognition is kept apart from the value,
        // because a track that has not started yet states 0:00 and that is still a duration.
        val closing = parts.lastOrNull()?.takeIf { it.contains(':') }?.let { duration(it) }
        val durationMs = closing ?: 0L
        // The kind of result opens the column ("Song • Amr Diab • Nour El Ain • 3:41"), and only
        // there is a word a label: an album called "Live" is an album. Read as it comes, the label
        // is the artist, and the player prints "Song" under the title.
        val named = parts.filterIndexed { index, part ->
            val closesAsDuration = index == parts.lastIndex && closing != null
            val opensAsType = index == 0 && isTypeLabel(part)
            !closesAsDuration && !opensAsType && !isCountLabel(part)
        }
        val artist = named.firstOrNull().orEmpty()
        val album = named.getOrNull(1)

        val videoId = row.text("playlistItemData", "videoId")
            ?: row.text(
                "overlay", "musicItemThumbnailOverlayRenderer", "content", "musicPlayButtonRenderer",
                "playNavigationEndpoint", "watchEndpoint", "videoId",
            )
            ?: row.text("navigationEndpoint", "watchEndpoint", "videoId")
            ?: return null

        val thumbnail = bestThumbnail(row)

        return RemoteSong(
            videoId = videoId,
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            thumbnailUrl = thumbnail,
            albumId = albumBrowseId(row),
        )
    }

    /** "3:41" or "1:02:03" to milliseconds; null when the field is not a duration at all. */
    fun duration(value: String): Long? {
        val pieces = value.trim().split(":")
        if (pieces.isEmpty() || pieces.size > 3) return null
        val numbers = pieces.map { it.toLongOrNull() ?: return null }
        return when (numbers.size) {
            1 -> numbers[0] * 1000L
            2 -> (numbers[0] * 60 + numbers[1]) * 1000L
            else -> (numbers[0] * 3600 + numbers[1] * 60 + numbers[2]) * 1000L
        }
    }

    /**
     * The result types YouTube Music puts at the front of a row's second column. The label comes
     * back in the language the request asked for, so it is matched in the ones the app asks for.
     */
    private val typeLabels = setOf(
        "song", "video", "single", "album", "ep", "playlist", "podcast", "show", "live", "artist",
        "أغنية", "فيديو", "ألبوم", "أسطوانة", "قائمة تشغيل", "بث", "فنان",
    )

    /** True for "Song", "Video" and their translations: a row's kind, never a name. */
    fun isTypeLabel(value: String): Boolean = value.trim().lowercase() in typeLabels

    /**
     * Words that name a count, as whole words. "10M views", "7.2 مليون مشاهدة", "106 مليون مشاهد
     * شهريًا". A video row puts one where an album would sit, and it is not an album.
     *
     * "عملية تشغيل" is the one YouTube uses for plays, and it is the one that reached the artist
     * line: an album page sends no per-track artist at all, so its row is [title, empty, play
     * count] and the empty column is dropped on the way in. Without these words the count took
     * the artist's place and the row read "52 مليون عملية تشغيل" under every track.
     */
    private val countWords = setOf(
        "view", "views", "viewer", "viewers", "subscriber", "subscribers", "audience",
        "listener", "listeners", "play", "plays",
        "مشاهدة", "مشاهد", "مشاهدات", "مشترك", "مشتركين", "مستمع", "مستمعين",
        // "تشغيل" is the word YouTube uses for plays. Only it, not "عمليات" on its own: an artist
        // can be called "2024 عمليات فنية", and a count is a number and its word, not either half.
        "تشغيل",
    )

    /** True for a play or subscriber count: a fact about the row, never its album. */
    fun isCountLabel(value: String): Boolean {
        val text = value.trim().lowercase()
        // A count is a number and its word: the number comes first, and the word has to be a word
        // of its own. Matched per token, so a channel called "2024 Interview Show" is a name: it
        // contains "view" inside "Interview" and holds no count word.
        if (text.isEmpty() || !text[0].isDigit()) return false
        // The space between the number and its unit is not always U+0020 in a localised response.
        return text.split(Regex("[\\s\\u00A0]+"))
            .map { it.trim('.', ',', '،', ':', '(', ')', '\u00AB', '\u00BB', '"') }
            .any { it in countWords }
    }

    /**
     * The largest picture the row offers.
     *
     * The thumbnails array runs smallest first, and entry zero is the 60px one. The player asks
     * YouTube for whatever size it draws (see `Song.artworkAt`), but a cover already cached as a
     * file cannot be resized, and the media session, the mini player and the search rows draw this
     * url as it is. So the row keeps the biggest picture it was given.
     */
    private fun bestThumbnail(row: JsonObject): String? {
        val music = row["thumbnail"] as? JsonObject ?: return null
        val renderer = music["musicThumbnailRenderer"] as? JsonObject ?: return null
        val thumb = renderer["thumbnail"] as? JsonObject ?: return null
        val thumbnails = thumb["thumbnails"] as? JsonArray ?: return null
        return largestThumbnail(thumbnails)
    }

    /** The biggest url in a thumbnails array; an unstated size, and a tie, go to the later entry. */
    fun largestThumbnail(thumbnails: JsonArray): String? =
        thumbnails
            .mapIndexedNotNull { index, element ->
                val entry = element as? JsonObject ?: return@mapIndexedNotNull null
                val url = (entry["url"] as? JsonPrimitive)?.contentOrNull ?: return@mapIndexedNotNull null
                val width = (entry["width"] as? JsonPrimitive)?.contentOrNull?.toIntOrNull() ?: 0
                val height = (entry["height"] as? JsonPrimitive)?.contentOrNull?.toIntOrNull() ?: 0
                Triple(url, width * height, index)
            }
            .maxWithOrNull(compareBy({ it.second }, { it.third }))
            ?.first
            ?.let { upscaleThumbnail(it) }

    /**
     * YouTube serves one picture at any size, with the size written into the url
     * ("=w60-h60-l90-rj"). The array's largest entry is a row's size, and everything that draws the
     * url as it is inherits it, so the size is raised here rather than the picture swapped.
     */
    fun upscaleThumbnail(url: String, min: Int = 544): String {
        val match = Regex("=w(\\d+)-h(\\d+)").find(url) ?: return url
        val width = match.groupValues[1].toIntOrNull() ?: return url
        if (width >= min) return url
        return url.replaceRange(match.range, "=w$min-h$min")
    }

    /**
     * The page's own header: the artist page's, which is the only place its numbers and its
     * description live, or the album and playlist page's, which is where the cover and the artist
     * it credits both live.
     */
    private fun pageHeader(root: JsonObject): JsonObject? {
        var found: JsonObject? = null
        fun visit(element: JsonElement?) {
            if (found != null) return
            when (element) {
                is JsonObject -> {
                    val header = (element["musicImmersiveHeaderRenderer"] as? JsonObject)
                        ?: (element["musicResponsiveHeaderRenderer"] as? JsonObject)
                        ?: (element["musicDetailHeaderRenderer"] as? JsonObject)
                    if (header != null) {
                        found = header
                        return
                    }
                    element.values.forEach { visit(it) }
                }
                is JsonArray -> element.forEach { visit(it) }
                else -> Unit
            }
        }
        visit(root)
        return found
    }

    /**
     * The channel's subscriber count as the page states it. A page the account is not subscribed
     * to offers a different button than one it is, and the two carry the count under different
     * keys, so all three are read before giving up.
     */
    private fun subscriberCount(header: JsonObject): String? {
        val button2 = (header["subscriptionButton2"] as? JsonObject)
            ?.get("subscribeButtonRenderer") as? JsonObject
        val button1 = (header["subscriptionButton"] as? JsonObject)
            ?.get("subscribeButtonRenderer") as? JsonObject
        return runsText(button2?.get("subscriberCountWithSubscribeText"))
            ?: runsText(button1?.get("longSubscriberCountText"))
            ?: runsText(button1?.get("shortSubscriberCountText"))
    }

    /**
     * A carousel on a page: the title YouTube gave it, and the items under it. A carousel with no
     * title or no rows is not a shelf worth drawing, so it is dropped rather than drawn empty.
     */
    private fun carouselSection(carousel: JsonObject): RemoteSection? {
        val header = (carousel["header"] as? JsonObject)
            ?.get("musicCarouselShelfBasicHeaderRenderer") as? JsonObject
        val title = runsText(header?.get("title")) ?: return null
        val contents = carousel["contents"] as? JsonArray ?: return null
        val items = contents.mapNotNull { element -> twoRowItem(element as? JsonObject) }
        if (items.isEmpty()) return null
        return RemoteSection(title, items)
    }

    /**
     * One item in a carousel: an album, a single, a video, a related artist or a playlist. It has
     * its own renderer rather than the list row a search page uses, so its lines and its endpoint
     * are read from there.
     */
    private fun twoRowItem(element: JsonObject?): RemoteBrowse? {
        val row = element?.get("musicTwoRowItemRenderer") as? JsonObject ?: return null
        val title = runsText(row["title"]) ?: return null
        val subtitle = runsText(row["subtitle"]) ?: runsText(row["subtitle2"]).orEmpty()
        val id = row.text("navigationEndpoint", "browseEndpoint", "browseId")
            ?: row.text("title", "runs", "0", "navigationEndpoint", "browseEndpoint", "browseId")
            ?: return null
        val thumbnail = (row["thumbnailRenderer"] as? JsonObject)
            ?.let { it["musicThumbnailRenderer"] as? JsonObject }
            ?.let { it["thumbnail"] as? JsonObject }
            ?.let { it["thumbnails"] as? JsonArray }
            ?.let { largestThumbnail(it) }
        return RemoteBrowse(
            id = id,
            title = title,
            subtitle = subtitle,
            thumbnailUrl = thumbnail,
            kind = kindOf(id),
        )
    }

    /** A text field made of runs, joined: a shelf's title, a carousel item's own lines. */
    private fun runsText(node: JsonElement?): String? {
        val runs = (node as? JsonObject)?.get("runs") as? JsonArray ?: return null
        val text = runs.joinToString("") { run ->
            ((run as? JsonObject)?.get("text") as? JsonPrimitive)?.contentOrNull.orEmpty()
        }.trim()
        return text.ifEmpty { null }
    }

    /**
     * The album a song row belongs to, when the row links one: the album is a browse endpoint
     * inside the row's own text runs, and `MPRE` is an album and nothing else in a song row.
     */
    private fun albumBrowseId(row: JsonObject): String? {
        var found: String? = null
        fun visit(element: JsonElement?) {
            if (found != null) return
            when (element) {
                is JsonObject -> {
                    val id = (element["browseEndpoint"] as? JsonObject)
                        ?.get("browseId") as? JsonPrimitive
                    val value = id?.contentOrNull
                    if (value != null && value.startsWith("MPRE")) {
                        found = value
                        return
                    }
                    element.values.forEach { visit(it) }
                }
                is JsonArray -> element.forEach { visit(it) }
                else -> Unit
            }
        }
        visit(row)
        return found
    }

    private fun JsonObject.text(vararg path: String): String? {
        var current: JsonElement = this
        for (step in path) {
            current = when (val node = current) {
                is JsonObject -> node[step] ?: return null
                is JsonArray -> node.getOrNull(step.toIntOrNull() ?: return null) ?: return null
                else -> return null
            }
        }
        return (current as? JsonPrimitive)?.contentOrNull
    }
}
