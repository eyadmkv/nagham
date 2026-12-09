package com.eyadmkv.nagham.data.lyrics

import org.json.JSONArray
import org.json.JSONObject

/** A search hit on Megalobiz: the id to ask for the words and the page to credit. */
internal data class MegalobizHit(val id: Long, val pageUrl: String?)

/**
 * Megalobiz: a public LRC API, free for personal and non-commercial use, with a link back to the
 * lyric's page as a condition. Last resort in the chain, so it is only asked when the sources
 * above it had nothing (docs/specs/lyrics-providers.md).
 */
class MegalobizProvider : LyricsProvider {

    override val source: LyricsSource = LyricsSource.Megalobiz

    override suspend fun fetch(query: LyricsQuery): Lyrics? {
        val url = buildString {
            append("https://api.megalobiz.com/api/public/v1/search?")
            append("title=").append(LyricsHttp.encode(query.title))
            append("&artist=").append(LyricsHttp.encode(query.artist))
            if (query.durationMs > 0) append("&duration=").append(query.durationMs / 1000)
            append("&limit=5")
        }
        val body = LyricsHttp.get(url) ?: return null
        val results = runCatching { JSONObject(body).optJSONArray("results") }.getOrNull() ?: return null
        val hit = pickHit(results, query.durationMs) ?: return null
        val sheetText = LyricsHttp.get("https://api.megalobiz.com/api/public/v1/lrc/${hit.id}") ?: return null
        val sheet = runCatching { JSONObject(sheetText) }.getOrNull() ?: return null
        val lrc = sheet.optString("lrc").takeIf { it.isNotBlank() } ?: return null
        val lyrics = LrcParser.parse(lrc, LyricsSource.Megalobiz)
        if (lyrics.isEmpty) return null
        return lyrics.copy(pageUrl = sheet.optString("url").takeIf { it.isNotBlank() } ?: hit.pageUrl)
    }

    /** The closest hit that runs as long as the file, within 3s; Megalobiz's own diff when it has one. */
    internal fun pickHit(results: JSONArray, durationMs: Long): MegalobizHit? {
        var best: MegalobizHit? = null
        var bestDiff = Long.MAX_VALUE
        for (index in 0 until results.length()) {
            val hit = results.optJSONObject(index) ?: continue
            val id = hit.optLong("id", 0L).takeIf { it > 0 } ?: continue
            val reported = hit.optLong("duration_diff", 0L).let { if (it > 0) it * 1000 else 0L }
            val delta = if (reported > 0) reported else durationDelta(hit.optDouble("duration", 0.0), durationMs)
            if (delta <= 3_000 && delta < bestDiff) {
                bestDiff = delta
                best = MegalobizHit(id, hit.optString("url").takeIf { it.isNotBlank() })
            }
        }
        return best
    }

    private fun durationDelta(seconds: Double, durationMs: Long): Long {
        if (seconds <= 0 || durationMs <= 0) return Long.MAX_VALUE
        return kotlin.math.abs(seconds * 1000 - durationMs).toLong()
    }
}
