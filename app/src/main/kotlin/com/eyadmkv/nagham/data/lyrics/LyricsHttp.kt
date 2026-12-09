package com.eyadmkv.nagham.data.lyrics

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** The app identifies itself to every provider; two of them require it (docs/specs/lyrics-providers.md). */
object LyricsHttp {

    const val AGENT = "Nagham/1.0 (https://eyadmkv.vercel.app/nagham; eyadmkv@gmail.com)"

    fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    /** A GET with the app's User-Agent, null on any failure. Never throws into the chain. */
    fun get(url: String, timeoutMs: Int = 2_500, headers: Map<String, String> = emptyMap()): String? {
        val connection = runCatching { URL(url).openConnection() as HttpURLConnection }.getOrNull() ?: return null
        return try {
            connection.requestMethod = "GET"
            connection.connectTimeout = timeoutMs
            connection.readTimeout = timeoutMs
            connection.setRequestProperty("User-Agent", AGENT)
            headers.forEach { (key, value) -> connection.setRequestProperty(key, value) }
            if (connection.responseCode != 200) return null
            connection.inputStream.bufferedReader().use { it.readText() }
        } catch (error: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    /** Seconds the provider says the recording runs, compared against the local file. */
    fun withinRecording(a: Double, b: Long): Boolean = kotlin.math.abs(a * 1000 - b) <= 3_000
}
