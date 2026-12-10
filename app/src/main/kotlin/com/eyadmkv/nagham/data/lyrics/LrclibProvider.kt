/*
 * Nagham - a music player for Android.
 * Copyright (C) 2026 Eyad Mohammed
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version. See LICENSE.
 *
 * Lifted from BitChord, commit 06b6585, shared/src/jvmSharedMain/kotlin/com/music/bitchord/
 * data/lyrics/LrcLib.kt. Modifications: returns Nagham's [Lyrics] parsed by Nagham's own
 * [LrcParser] rather than BitChord's LyricLine list; the request goes through Nagham's
 * [LyricsHttp] so every provider identifies itself the same way; okhttp and kotlinx-serialization
 * replaced by HttpURLConnection and org.json, which is what the rest of Nagham's providers use;
 * the word-run and gap handling stays in the parser that already does it. The two-step exact-then-
 * fuzzy request, the title and artist cleaning and the closest-duration choice are BitChord's.
 * Date: 2026-12-10.
 */
package com.eyadmkv.nagham.data.lyrics

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

/**
 * Lyrics from LRCLIB - a free, key-less, community lyrics database.
 *
 * Two calls: an exact `get` keyed on artist + title + duration, and a fuzzy `search` when that
 * misses. The exact endpoint is what the old code asked alone, with the player's own duration, and
 * it is an exact-recording endpoint: a track whose YouTube upload runs 319s and whose catalogue
 * entry runs 303s is a miss there, and so is a title carrying "(Official Video)". The search takes
 * the hit closest in length to what is actually playing, because the same song in a different edit
 * drifts against the words.
 *
 * Results are line-synced `[mm:ss.xx]` LRC - LRCLIB has no word-level timing, so highlighting is
 * per line.
 */
class LrclibProvider(private val timeoutMs: Int = 6_000) : LyricsProvider {

    override val source: LyricsSource = LyricsSource.Lrclib

    override suspend fun fetch(query: LyricsQuery): Lyrics? {
        val title = query.title.forLyricsSearch()
        val artist = query.artist.artistForLyricsSearch()
        val seconds = (query.durationMs / 1000).toInt()

        val lrc = exactMatch(title, artist, seconds) ?: bestSearchHit(title, artist, seconds)
            ?: return null
        val lyrics = LrcParser.parse(lrc, LyricsSource.Lrclib)
        return lyrics.takeIf { !it.isEmpty }
    }

    private fun exactMatch(title: String, artist: String, seconds: Int): String? {
        val url = buildString {
            append("https://lrclib.net/api/get?")
            append("track_name=").append(LyricsHttp.encode(title))
            append("&artist_name=").append(LyricsHttp.encode(artist))
            if (seconds > 0) append("&duration=").append(seconds)
        }
        val body = LyricsHttp.get(url, timeoutMs) ?: return null
        val json = runCatching { JSONObject(body) }.getOrNull() ?: return null
        return json.optString("syncedLyrics").takeIf { it.isNotBlank() }
    }

    /**
     * Fuzzy fallback. Prefers whichever hit is closest in length to what is actually playing.
     *
     * A hit with no `syncedLyrics` is dropped rather than falling back to its plain text: plain
     * words have no clock, and the pane would draw every line at 0:00.
     */
    private fun bestSearchHit(title: String, artist: String, seconds: Int): String? {
        val url = buildString {
            append("https://lrclib.net/api/search?")
            append("track_name=").append(LyricsHttp.encode(title))
            append("&artist_name=").append(LyricsHttp.encode(artist))
        }
        val body = LyricsHttp.get(url, timeoutMs) ?: return null
        return bestSynced(body, seconds)
    }

    companion object {
        /** The `syncedLyrics` of the hit closest in length to [seconds], for a search response. */
        internal fun bestSynced(body: String, seconds: Int): String? {
            val hits = runCatching { JSONArray(body) }.getOrNull() ?: return null
            var best: String? = null
            var bestDistance = Double.MAX_VALUE
            for (index in 0 until hits.length()) {
                val hit = hits.optJSONObject(index) ?: continue
                val lrc = hit.optString("syncedLyrics")
                if (lrc.isBlank()) continue
                val duration = hit.optDouble("duration", 0.0)
                val distance = if (seconds <= 0) 0.0 else abs(duration - seconds)
                if (distance < bestDistance) {
                    bestDistance = distance
                    best = lrc
                }
            }
            return best
        }
    }
}
