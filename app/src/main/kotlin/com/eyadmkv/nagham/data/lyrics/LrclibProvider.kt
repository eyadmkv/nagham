package com.eyadmkv.nagham.data.lyrics

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * LRCLIB, the first provider in the chain: a public lookup by artist, title and duration that
 * returns LRC in `syncedLyrics`. It asks for no key and no account, which is why it leads
 * (specs/lyrics-providers.md).
 */
class LrclibProvider(private val timeoutMs: Int = 6_000) : LyricsProvider {

    override val source: LyricsSource = LyricsSource.Lrclib

    override suspend fun fetch(query: LyricsQuery): Lyrics? {
        val url = buildString {
            append("https://lrclib.net/api/get?")
            append("artist_name=").append(encode(query.artist))
            append("&track_name=").append(encode(query.title))
            if (query.album.isNotBlank()) append("&album_name=").append(encode(query.album))
            if (query.durationMs > 0) append("&duration=").append(query.durationMs / 1000)
        }
        val body = get(url) ?: return null
        val json = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val synced = json.optString("syncedLyrics").takeIf { it.isNotBlank() }
        val plain = json.optString("plainLyrics").takeIf { it.isNotBlank() }
        val text = synced ?: plain?.let { toLrc(it) } ?: return null
        val lyrics = LrcParser.parse(text, LyricsSource.Lrclib)
        return lyrics.takeIf { !it.isEmpty }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun get(url: String): String? {
        val connection = runCatching { URL(url).openConnection() as HttpURLConnection }.getOrNull() ?: return null
        return try {
            connection.requestMethod = "GET"
            connection.connectTimeout = timeoutMs
            connection.readTimeout = timeoutMs
            connection.setRequestProperty("User-Agent", "Nagham/1.0 (https://eyadmkv.vercel.app/nagham)")
            connection.setRequestProperty("Accept", "application/json")
            if (connection.responseCode != 200) return null
            connection.inputStream.bufferedReader().use { it.readText() }
        } catch (error: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    /** Plain lyrics have no timings; they are shown as whole lines with no clock. */
    private fun toLrc(plain: String): String = plain.lines().joinToString("\n") { line ->
        if (line.isBlank()) "" else "[00:00.00]$line"
    }
}
