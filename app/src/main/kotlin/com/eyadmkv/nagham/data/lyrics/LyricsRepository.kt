package com.eyadmkv.nagham.data.lyrics

import android.content.Context
import android.net.ConnectivityManager
import com.eyadmkv.nagham.data.db.LyricsCacheEntity
import com.eyadmkv.nagham.data.db.NaghamDatabase
import com.eyadmkv.nagham.data.model.Track
import com.eyadmkv.nagham.data.prefs.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withContext
import java.io.File

/** What a provider needs to look a track up. */
data class LyricsQuery(val title: String, val artist: String, val album: String, val durationMs: Long)

/** One source in the chain. */
interface LyricsProvider {
    val source: LyricsSource
    suspend fun fetch(query: LyricsQuery): Lyrics?
}

/**
 * The chain from ROADMAP (lyrics §1-3): the file's own tag, then an `.lrc` beside it, then the
 * Room cache, then the providers in order. Nothing touches the network unless the user turned
 * online words on, and the cache keeps hits 30 days and misses 7 (5 MB cap).
 */
class LyricsRepository(
    private val context: Context,
    private val database: NaghamDatabase,
    private val settings: Settings,
    private val providers: List<LyricsProvider> = listOf(
        LrclibProvider(),
        LrcRedProvider(),
        MegalobizProvider(),
        BetterLyricsProvider(),
    ),
) {

    private val hitsTtl = 30L * 24 * 60 * 60 * 1000
    private val missesTtl = 7L * 24 * 60 * 60 * 1000
    private val capBytes = 5L * 1024 * 1024

    /** The order the chain tries, for the checklist and the badge's source list. */
    val order: List<LyricsSource> =
        listOf(LyricsSource.Embedded, LyricsSource.Sidecar) + providers.map { it.source }

    suspend fun forTrack(track: Track): Lyrics? {
        tagLyrics(track)?.let { return it }
        sidecar(track)?.let { return it }
        val key = keyOf(track)
        cached(key)?.let { return it }
        if (!onlineEnabled()) return null
        return chain(LyricsQuery(track.title, track.artist, track.album, track.durationMs), key, track.durationMs)
    }

    /**
     * The words for a stream.
     *
     * A stream has no file and no library row - its media id is a video id - so there is no tag and
     * no sidecar to read, and the query is built from what the player itself is showing. Everything
     * after that is the same chain: the cache, then the providers in order.
     */
    suspend fun forStream(
        mediaId: String,
        title: String,
        artist: String,
        album: String,
        durationMs: Long,
    ): Lyrics? {
        if (title.isBlank()) return null
        val key = streamKey(mediaId, title, artist)
        cached(key)?.let { return it }
        if (!onlineEnabled()) return null
        return chain(LyricsQuery(title, artist, album, durationMs), key, durationMs)
    }

    /**
     * The provider chain itself.
     *
     * Off the main thread, deliberately. Every provider is a blocking HttpURLConnection call, and
     * the caller is a viewModelScope launch, which runs on Main: on Main the connection is refused
     * with NetworkOnMainThreadException, which each provider catches and reports as "nothing found".
     * That is why every track came back empty and the pane waited on its placeholder for good, with
     * the online lookup turned on and working fine.
     */
    private suspend fun chain(query: LyricsQuery, key: String, durationMs: Long): Lyrics? =
        withContext(Dispatchers.IO) {
            // Each provider gets 2.5s and the whole chain 6s, so a slow service never holds the screen.
            val deadline = System.currentTimeMillis() + 6_000
            for (provider in providers) {
                val left = deadline - System.currentTimeMillis()
                if (left <= 0) break
                val found = runCatching {
                    withTimeout(minOf(2_500L, left)) { provider.fetch(query) }
                }.getOrNull() ?: continue
                if (!matchesRecording(found, durationMs)) continue
                store(key, found, hit = true)
                return@withContext found
            }
            store(key, null, hit = false)
            null
        }

    /** Cached words, when they are still fresh. */
    suspend fun cached(track: Track): Lyrics? = cached(keyOf(track))

    private suspend fun cached(key: String): Lyrics? = withContext(Dispatchers.IO) {
        val row = database.dao().lyrics(key) ?: return@withContext null
        val ttl = if (row.hit) hitsTtl else missesTtl
        if (System.currentTimeMillis() - row.fetchedAt > ttl) return@withContext null
        if (!row.hit) return@withContext null
        val source = LyricsSource.entries.firstOrNull { it.id == row.source } ?: LyricsSource.Lrclib
        val page = row.payload.lineSequence().firstOrNull { it.startsWith("[page:") }
            ?.removePrefix("[page:")?.removeSuffix("]")
        LrcParser.parse(row.payload, source).copy(pageUrl = page)
    }

    private suspend fun store(key: String, lyrics: Lyrics?, hit: Boolean) = withContext(Dispatchers.IO) {
        val payload = lyrics?.let { serialize(it) } ?: ""
        database.dao().saveLyrics(
            LyricsCacheEntity(
                key = key,
                source = lyrics?.source?.id ?: "",
                payload = payload,
                fetchedAt = System.currentTimeMillis(),
                hit = hit,
            ),
        )
        database.dao().pruneLyrics(System.currentTimeMillis() - hitsTtl)
        // 5 MB cap: drop the oldest rows until the cache fits again. The old loop pruned once
        // and broke, so a cache that was over the cap stayed over it forever.
        var over = database.dao().lyricsBytes() - capBytes
        if (over > 0) {
            for (row in database.dao().lyricsByAge()) {
                if (over <= 0) break
                database.dao().deleteLyrics(row.key)
                over -= row.bytes
            }
        }
    }

    /** The LRC text is what the cache holds, so a cached row parses back to the same lines. */
    private fun serialize(lyrics: Lyrics): String = buildString {
        lyrics.pageUrl?.let { append("[page:").append(it).append("]\n") }
        append("[offset:").append(lyrics.offsetMs).append("]\n")
        lyrics.lines.forEach { line ->
            append(stamp(line.startMs))
            line.words.forEach { word -> append('<').append(stamp(word.startMs)).append('>') }
            if (line.words.isNotEmpty()) {
                append(' ')
                line.words.forEach { append(it.text).append(' ') }
            } else {
                append(line.text)
            }
            append('\n')
        }
    }

    private fun stamp(ms: Long): String {
        val total = ms.coerceAtLeast(0)
        return "%02d:%02d.%02d".format(total / 60_000, (total % 60_000) / 1_000, (total % 1_000) / 10)
    }

    private fun keyOf(track: Track): String =
        "${track.title.trim().lowercase()}|${track.artist.trim().lowercase()}|${track.durationMs / 1000}"

    /**
     * A stream's cache key. The video id names the recording exactly, so it leads; the title and
     * artist are there so a re-upload with a new id is not served the old one's words by accident.
     */
    private fun streamKey(mediaId: String, title: String, artist: String): String =
        "stream:$mediaId|${title.trim().lowercase()}|${artist.trim().lowercase()}"

    // ---- local first ------------------------------------------------------------------------

    private fun tagLyrics(track: Track): Lyrics? = runCatching {
        val file = File(track.path)
        if (!file.exists() || !file.canRead()) return null
        val head = file.inputStream().use { stream -> ByteArray(minOf(file.length(), 512 * 1024L).toInt()).also { stream.read(it) } }
        val text = TagLyrics.embedded(head) ?: return null
        parse(text, LyricsSource.Embedded)
    }.getOrNull()

    private fun sidecar(track: Track): Lyrics? = runCatching {
        val audio = File(track.path)
        val candidates = listOf(
            File(audio.parentFile, audio.nameWithoutExtension + ".lrc"),
            File(audio.parentFile, audio.nameWithoutExtension + ".ttml"),
        )
        val file = candidates.firstOrNull { it.exists() && it.canRead() } ?: return null
        val text = file.readText()
        if (file.extension.equals("ttml", true)) TtmlParser.parse(text) else parse(text, LyricsSource.Sidecar)
    }.getOrNull()

    private fun parse(text: String, source: LyricsSource): Lyrics? {
        val lyrics = LrcParser.parse(text, source)
        return lyrics.takeIf { !it.isEmpty }
    }

    private suspend fun onlineEnabled(): Boolean {
        // A DataStore read is a disk read. runBlocking here blocked whatever called it, and the
        // caller is a viewModelScope launch on Main.
        val prefs = runCatching { settings.flow.first() }.getOrNull() ?: return false
        if (!prefs.onlineLyrics) return false
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}

/**
 * A sheet has to look like this recording: at least four timed lines, and nothing timed more than
 * 5s past the track. Both are the signature of the wrong recording or a stub.
 */
internal fun matchesRecording(lyrics: Lyrics, durationMs: Long): Boolean {
    if (lyrics.lines.count { it.startMs > 0 } < 4) return false
    if (durationMs <= 0) return true
    return lyrics.lines.maxOf { it.startMs } <= durationMs + 5_000
}
