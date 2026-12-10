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
        var continuation: String? = null

        fun walk(element: JsonElement?) {
            when (element) {
                is JsonArray -> element.forEach { walk(it) }
                is JsonObject -> {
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
        return RemotePage(songs.values.toList(), continuation, browse.values.toList())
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
        val thumbnail = row.lastThumbnail()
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
        val durationMs = parts.lastOrNull()?.let { duration(it) } ?: 0L
        val artist = parts.firstOrNull().orEmpty()
        val album = parts.getOrNull(1)?.takeIf { duration(it) == null }

        val videoId = row.text("playlistItemData", "videoId")
            ?: row.text(
                "overlay", "musicItemThumbnailOverlayRenderer", "content", "musicPlayButtonRenderer",
                "playNavigationEndpoint", "watchEndpoint", "videoId",
            )
            ?: row.text("navigationEndpoint", "watchEndpoint", "videoId")
            ?: return null

        val thumbnail = row.lastThumbnail()

        return RemoteSong(
            videoId = videoId,
            title = title,
            artist = artist,
            album = album,
            durationMs = durationMs,
            thumbnailUrl = thumbnail,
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
     * The largest thumbnail a row carries. The array is ordered smallest first, so index 0 - which
     * is what this used to take - is a 60px square drawn full-bleed behind the player.
     */
    private fun JsonObject.lastThumbnail(): String? {
        val list = arrayAt("thumbnail", "musicThumbnailRenderer", "thumbnail", "thumbnails")
            ?: return null
        return list.asReversed().firstNotNullOfOrNull { entry ->
            ((entry as? JsonObject)?.get("url") as? JsonPrimitive)?.contentOrNull
                ?.takeIf { it.isNotBlank() }
        }
    }

    private fun JsonObject.arrayAt(vararg path: String): JsonArray? {
        var current: JsonElement = this
        for (step in path) {
            current = when (val node = current) {
                is JsonObject -> node[step] ?: return null
                is JsonArray -> node.getOrNull(step.toIntOrNull() ?: return null) ?: return null
                else -> return null
            }
        }
        return current as? JsonArray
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
