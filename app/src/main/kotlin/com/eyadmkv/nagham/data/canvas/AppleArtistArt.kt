/*
 * Lifted from BitChord (github.com/kushagrasinghx/BitChord), commit 06b6585, GPL-3.0.
 * Modified for Nagham on 2026-12-10: BitChord's repository returns a whole header (hero still,
 * logo, Apple's colours, clip). Nagham already has its own still and draws no logo, so this keeps
 * only the clip, and its cache is a small in-memory map instead of BitChord's LRU of entries.
 * Nagham is GPL-3.0 as well, so this file stays under that licence and the corresponding
 * source ships with every build (docs/RELEASING.md).
 */
package com.eyadmkv.nagham.data.canvas

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URLEncoder

/**
 * The looping artist clip Apple Music's artist page plays at the top, found from nothing but the
 * artist's name and the titles the YouTube page already vouches for.
 *
 * Two public, unauthenticated requests: the iTunes search API turns the name into an Apple Music
 * artist id, and the artist's own music.apple.com page carries its header art in the JSON it embeds
 * for hydration. That JSON is not an API Apple publishes, so every step here treats a surprise as
 * "no clip": the artwork the page already fetched is underneath and nothing waits on this.
 *
 * A name is not an identity, so a same-named Apple artist is only taken when their catalogue shares
 * a song or release title with the YouTube page's own ([AppleCatalogue.sharesTitles]). Every
 * same-named candidate is checked, not just the highest-ranked one.
 *
 * Caching: in memory for the life of the app process, one entry per artist name. A clip found is
 * kept; a settled "no clip" is kept for ten minutes and then asked again, so a page visited twice
 * costs one request and a bad minute does not stick. Nothing is written to disk, and a failure is
 * never retried in a loop - the next visit is the retry.
 */
object AppleArtistArtRepository {

    private const val CACHE_SIZE = 64
    private const val NO_CLIP_TTL_MS = 10 * 60_000L

    private class Entry(val clipUrl: String?, val atMs: Long)

    private val cache = HashMap<String, Entry>()

    /** What is already known for [artistName] without a request, or null when nothing is. */
    fun cached(artistName: String): String? {
        val key = AppleCatalogue.matchKey(artistName)
        if (key.isEmpty()) return null
        val entry = synchronized(cache) { cache[key] } ?: return null
        if (entry.clipUrl != null) return entry.clipUrl
        return null
    }

    /**
     * The clip for [artistName], or null when Apple has none - or none that provably is this
     * artist. [titles] gives the page's own song and release titles; it is only asked on a cache
     * miss. Never throws, never blocks the caller's thread.
     */
    suspend fun clip(artistName: String, titles: () -> List<String>): String? {
        val key = AppleCatalogue.matchKey(artistName)
        if (key.isEmpty()) return null
        synchronized(cache) { cache[key] }?.let { entry ->
            val settled = entry.clipUrl != null || System.currentTimeMillis() - entry.atMs < NO_CLIP_TTL_MS
            if (settled) return entry.clipUrl
        }
        val proof = AppleCatalogue.keys(runCatching { titles() }.getOrDefault(emptyList()))
        if (proof.isEmpty()) return null
        val found = withContext(Dispatchers.IO) {
            runCatching { lookup(artistName, key, proof) }.getOrNull()
        }
        synchronized(cache) {
            if (cache.size >= CACHE_SIZE) cache.clear()
            cache[key] = Entry(found, System.currentTimeMillis())
        }
        return found
    }

    private fun lookup(artistName: String, key: String, proof: Set<String>): String? {
        val search = AppleCatalogue.get(
            "https://itunes.apple.com/search?term=" + URLEncoder.encode(artistName, "UTF-8") +
                "&entity=musicArtist&limit=5",
        ) ?: return null
        val results = runCatching { JSONObject(search).optJSONArray("results") }.getOrNull() ?: return null
        var page: String? = null
        for (i in 0 until results.length()) {
            val row = results.optJSONObject(i) ?: continue
            if (AppleCatalogue.matchKey(row.optString("artistName")) != key) continue
            val id = row.optLong("artistId").takeIf { it > 0 } ?: continue
            if (!AppleCatalogue.sharesTitles(id, proof)) continue
            // The link carries the artist's slug; the bare id answers with a redirect to it, one
            // more round trip for the same page.
            page = row.optString("artistLinkUrl").substringBefore('?').takeIf { it.isNotBlank() }
                ?: "https://music.apple.com/us/artist/$id"
            break
        }
        if (page == null) return null
        val html = AppleCatalogue.get(page) ?: return null
        return clipOf(html)
    }

    /** The clip's HLS playlist url out of the page's embedded header, or null. */
    fun clipOf(html: String): String? {
        val header = AppleCatalogue.findHeader(AppleCatalogue.pageData(html)) ?: return null
        return header.optJSONObject("videoArtwork")
            ?.optJSONObject("dictionary")
            ?.optJSONObject("motionArtistSquare1x1")
            ?.optString("video")
            ?.takeIf { it.startsWith("http") }
    }
}
