/*
 * Lifted from BitChord (github.com/kushagrasinghx/BitChord), commit 06b6585, GPL-3.0.
 * Modified for Nagham on 2026-12-10: reads Nagham's RemotePage instead of BitChord's DetailPage,
 * and fetches with the JDK's own connection rather than BitChord's shared OkHttp client.
 * Nagham is GPL-3.0 as well, so this file stays under that licence and the corresponding
 * source ships with every build (docs/RELEASING.md).
 */
package com.eyadmkv.nagham.data.canvas

import com.eyadmkv.nagham.data.streaming.RemotePage
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * Proof that an Apple Music artist found by name is the YouTube artist meant.
 *
 * A name is not an identity: Apple has a "Krsna" who is not YouTube's KR$NA, and the iTunes search
 * ranks either first depending on the day. So anything borrowed from Apple for a YouTube artist -
 * here, the looping artist clip behind the header - is taken only from an Apple artist whose own
 * catalogue shares a song or release title with the YouTube page's.
 */
object AppleCatalogue {

    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/141.0 Safari/537.36"

    /**
     * Case, accents and punctuation are not what makes two names different. A `$` standing in for
     * an S is read as one: Apple's KR$NA is YouTube's Krsna.
     */
    fun matchKey(name: String): String =
        java.text.Normalizer.normalize(
            name.lowercase(Locale.ROOT).replace('$', 's'),
            java.text.Normalizer.Form.NFD,
        ).filter { it.isLetterOrDigit() }

    /**
     * A title reduced to what both services agree on: Apple appends " - Single" or " - EP" and
     * folds features into the title, YouTube does neither. Too short a title ("War", "Intro")
     * proves nothing and is dropped.
     */
    fun titleKey(title: String): String? =
        matchKey(
            title.substringBefore(" (").substringBefore(" [")
                .removeSuffix(" - Single").removeSuffix(" - EP"),
        ).takeIf { it.length >= 4 }

    /** [titles] as the keys [sharesTitles] compares; empty means nothing to prove with. */
    fun keys(titles: Collection<String>): Set<String> = titles.mapNotNullTo(HashSet(), ::titleKey)

    /**
     * Whether Apple artist [artistId] has a song or release whose [titleKey] is in [keys]. One
     * lookup covers both: each track row carries its album's name. A failed request counts as no -
     * not borrowing is the safe answer.
     */
    fun sharesTitles(artistId: Long, keys: Set<String>): Boolean {
        if (keys.isEmpty()) return false
        val body = get("https://itunes.apple.com/lookup?id=$artistId&entity=song&limit=200") ?: return false
        val rows = runCatching { JSONObject(body).optJSONArray("results") }.getOrNull() ?: return false
        for (i in 0 until rows.length()) {
            val row = rows.optJSONObject(i) ?: continue
            for (field in listOf("trackName", "collectionName")) {
                val title = row.optString(field)
                if (title.isNotBlank() && titleKey(title) in keys) return true
            }
        }
        return false
    }

    /**
     * The titles a YouTube artist page vouches for: its songs and its own releases (`MPRE…`
     * pages). Playlists and other artists on its shelves are not its catalogue.
     */
    fun titlesOf(page: RemotePage): List<String> =
        page.songs.map { it.title } +
            page.sections.flatMap { it.items }
                .filter { it.id.startsWith("MPRE") }
                .map { it.title }

    /** One GET, no redirects followed twice, no retry: a miss is an answer here. */
    fun get(url: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("User-Agent", USER_AGENT)
                connectTimeout = 10_000
                readTimeout = 15_000
            }
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.bufferedReader().use { it.readText() }
        } catch (e: IOException) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    /** Apple's embedded page data, as the object tree the header lookup walks. */
    fun pageData(html: String): Any? {
        val marker = html.indexOf("id=\"serialized-server-data\"")
        if (marker < 0) return null
        val start = html.indexOf('>', marker) + 1
        val end = html.indexOf("</script>", start)
        if (start <= 0 || end < 0) return null
        return runCatching { JSONObject("{\"d\":" + html.substring(start, end) + "}").opt("d") }
            .getOrNull()
    }

    /** The first object anywhere in [node] that has an `artistLogo` key: Apple's artist header. */
    fun findHeader(node: Any?): JSONObject? {
        when (node) {
            is JSONObject -> {
                if (node.has("artistLogo")) return node
                val keys = node.keys()
                while (keys.hasNext()) findHeader(node.opt(keys.next()))?.let { return it }
            }
            is JSONArray -> for (i in 0 until node.length()) findHeader(node.opt(i))?.let { return it }
        }
        return null
    }
}
