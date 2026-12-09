package com.eyadmkv.nagham.data.lyrics

import org.json.JSONObject

/**
 * Better Lyrics: the word-level source. It answers with TTML whose spans carry syllable timings,
 * which is what the word-by-word fill needs. A cache miss without a key answers 401, so this
 * provider is skipped rather than retried; the link back to the project lives on the credits
 * screen (docs/specs/lyrics-providers.md).
 */
class BetterLyricsProvider : LyricsProvider {

    override val source: LyricsSource = LyricsSource.BetterLyrics

    override suspend fun fetch(query: LyricsQuery): Lyrics? {
        val url = buildString {
            append("https://api.betterlyrics.org/getLyrics?")
            append("s=").append(LyricsHttp.encode(query.title))
            append("&a=").append(LyricsHttp.encode(query.artist))
            if (query.album.isNotBlank()) append("&al=").append(LyricsHttp.encode(query.album))
            if (query.durationMs > 0) append("&d=").append(query.durationMs / 1000)
        }
        val body = LyricsHttp.get(url) ?: return null
        val ttml = runCatching { JSONObject(body).optString("ttml") }.getOrNull() ?: return null
        if (ttml.isBlank()) return null
        val lyrics = TtmlParser.parse(ttml, LyricsSource.BetterLyrics) ?: return null
        return lyrics.copy(pageUrl = "https://betterlyrics.org")
    }
}
