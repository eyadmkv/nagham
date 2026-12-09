package com.eyadmkv.nagham.data.lyrics

import org.json.JSONArray
import org.json.JSONObject

/**
 * lrc.red (formerly BiniLyrics), keyed on ISRC. The search gives hits with an ISRC, the sheet
 * gives the files, and the `.lrc` gives word-synced words in the enhanced format. Credit with a
 * link back is a condition of using it, so the sheet's own page travels with the lyrics
 * (docs/specs/lyrics-providers.md).
 */
class LrcRedProvider : LyricsProvider {

    override val source: LyricsSource = LyricsSource.LrcRed

    override suspend fun fetch(query: LyricsQuery): Lyrics? {
        val term = LyricsHttp.encode("${query.title} ${query.artist}".trim())
        val search = LyricsHttp.get("https://lrc.red/search.json?q=$term") ?: return null
        val hits = runCatching { JSONObject(search).optJSONArray("hits") }.getOrNull() ?: return null
        val isrc = bestIsrc(hits, query) ?: return null
        val sheetText = LyricsHttp.get("https://lrc.red/s/$isrc.json") ?: return null
        val sheet = runCatching { JSONObject(sheetText) }.getOrNull() ?: return null
        val files = sheet.optJSONObject("files") ?: return null
        val lrcUrl = files.optString("lrc").takeIf { it.isNotBlank() } ?: return null
        val lrc = LyricsHttp.get(lrcUrl) ?: return null
        val lyrics = LrcParser.parse(lrc, LyricsSource.LrcRed)
        if (lyrics.isEmpty) return null
        return lyrics.copy(pageUrl = sheet.optString("page").takeIf { it.isNotBlank() })
    }

    /** The hit whose duration is the same recording, or whose title and artist are the same. */
    internal fun bestIsrc(hits: JSONArray, query: LyricsQuery): String? {
        var fallback: String? = null
        for (index in 0 until hits.length()) {
            val hit = hits.optJSONObject(index) ?: continue
            val isrc = hit.optString("isrc").takeIf { it.isNotBlank() } ?: continue
            val duration = hit.optDouble("duration", 0.0)
            val sameTitle = hit.optString("title").equals(query.title, ignoreCase = true)
            val sameArtist = hit.optString("artist").equals(query.artist, ignoreCase = true)
            if (sameTitle && sameArtist) {
                if (query.durationMs <= 0 || LyricsHttp.withinRecording(duration, query.durationMs)) return isrc
                if (fallback == null) fallback = isrc
            }
        }
        return fallback
    }
}
