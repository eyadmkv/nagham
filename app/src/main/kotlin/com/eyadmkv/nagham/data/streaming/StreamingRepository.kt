package com.eyadmkv.nagham.data.streaming

import android.content.Context
import android.net.Uri
import com.eyadmkv.nagham.data.model.Track
import com.metrolist.innertubex.extraction.AudioQuality
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout

/**
 * What the rest of the app talks to for streaming.
 *
 * The layers are separate on purpose: [WebViewBotGuardMinter] runs attestation, [TokenService]
 * caches it, [InnerTubeStreamClient] is the only file that knows the library, and
 * [StreamResolver] owns the single flight and the caches. This class just wires them in one place
 * so the object graph in NaghamApp stays one line.
 */
class StreamingRepository(context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val minter = WebViewBotGuardMinter(context.applicationContext)
    private val tokens = TokenService(minter, scope)
    /**
     * What the extractor is asked for. A plain mutable value, not a flow: the provider below reads
     * it on every extraction, so a change in Settings applies to the next track.
     */
    @Volatile
    var audioQuality: AudioQuality = AudioQuality.HIGH

    /**
     * Whether the phone has a network that actually reaches the internet. This is the only thing
     * that may produce [StreamFailure.Offline]: "this needs a connection" has to mean the device
     * is offline, not that YouTube answered with something we did not like.
     */
    private val hasNetwork: () -> Boolean = {
        runCatching {
            val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE)
                as android.net.ConnectivityManager
            val network = manager.activeNetwork ?: return@runCatching false
            val caps = manager.getNetworkCapabilities(network) ?: return@runCatching false
            caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }.getOrDefault(true)
    }

    private val client = InnerTubeStreamClient(
        tokens = InnerTubeTokenProvider(tokens),
        quality = { audioQuality },
        hasNetwork = hasNetwork,
    )
    private val resolver = StreamResolver(client, scope)

    // ---------------------------------------------------------------- reading

    suspend fun search(
        query: String,
        params: String? = null,
        continuation: String? = null,
    ): Result<RemotePage> =
        runCatching { client.search(query, params, continuation) }
            .recoverCatching { throw it.classified() }

    /**
     * The artist page whose own name is exactly [name], or null.
     *
     * A credit with no channel id behind it - every streamed track's artist, and most second
     * credits - has to be looked up by name, and a name search answers with whoever YouTube ranks
     * first. Opening that would put a stranger's face behind the track, so only a row whose title
     * is the same name after [normalizedArtistName] counts, and nothing opens on a miss. Copied
     * from BitChord's `YtMusicRepository.findArtistPageId` (GPL-3.0, commit 06b6585).
     *
     * Two different artists who spell their name the same way are not told apart here: the first
     * exact match is the one that opens.
     */
    suspend fun findArtistPageId(name: String): Result<String?> = runCatching {
        val wanted = normalizedArtistName(name)
        if (wanted.isEmpty()) return@runCatching null
        search(name, SearchFilter.ARTISTS.params).getOrThrow()
            .browse
            .firstOrNull { it.kind == BrowseKind.ARTIST && normalizedArtistName(it.title) == wanted }
            ?.id
    }

    suspend fun browse(browseId: String, continuation: String? = null): Result<RemotePage> =
        runCatching { client.browse(browseId, continuation) }
            .recoverCatching { throw it.classified() }

    /** Offline only when the phone is: everything else says the request failed. */
    private fun Throwable.classified(): StreamFailure = when {
        this is StreamFailure -> this
        !hasNetwork() -> StreamFailure.Offline(this)
        else -> StreamFailure.RequestFailed(this::class.java.simpleName, this)
    }

    // ------------------------------------------------------------- extraction

    /**
     * Ids whose SABR session failed on this device. In memory only: a restart tries SABR again,
     * because a failure can come from a stale attestation rather than from the track.
     */
    private val sabrFailed: MutableSet<String> = java.util.Collections.synchronizedSet(mutableSetOf())

    suspend fun resolve(videoId: String): Result<ResolvedAudio> =
        resolver.resolve(videoId, preferProgressive = sabrFailed.contains(videoId))

    /** The player's SABR session did not work for this id; the next attempt goes to a url. */
    fun noteSabrFailed(videoId: String) {
        sabrFailed.add(videoId)
    }

    /**
     * A resolved stream for the player's data source, which is a blocking call on a loading thread.
     *
     * A rejected token is invalidated and retried once: the second mint is a different token, and
     * on a stale attestation that is the difference between playing and not.
     */
    fun audioFor(videoId: String): ResolvedAudio = runBlocking {
        withTimeout(RESOLVE_TIMEOUT_MS) {
            val direct = sabrFailed.contains(videoId)
            val first = resolver.resolve(videoId, preferProgressive = direct)
            val failure = first.exceptionOrNull()
            if (failure is StreamFailure.TokenRejected || failure is StreamFailure.TokenRequired) {
                tokens.invalidate()
                resolver.forget(videoId)
                resolver.resolve(videoId, preferProgressive = direct).getOrThrow()
            } else {
                first.getOrThrow()
            }
        }
    }

    /** What to play for a remote song: the file on the phone when there is one. */
    fun playable(song: RemoteSong, library: List<Track>): LocalFirst.Playable = LocalFirst.choose(song, library)

    /** The player's uri for a stream; the data source turns it into a signed url at open time. */
    fun uriFor(videoId: String): Uri = Uri.parse("$SCHEME://video/$videoId")

    fun videoIdOf(uri: Uri): String? =
        if (uri.scheme == SCHEME) uri.lastPathSegment else null

    // ------------------------------------------------------------- downloads

    /**
     * Fetch a resolved stream into [sink] for offline listening.
     *
     * Downloads always take the direct-url path: a SABR session belongs to the player's transport
     * and cannot be replayed from a file, so the extraction is asked for a progressive url.
     *
     * A refused token is dropped and the extraction retried once, the same rule [audioFor] follows
     * for playback, because the second mint is a different token and on a stale attestation that is
     * the difference between a file and a failure. A removed track (410) is the track's, not ours,
     * and is not retried. A half-written file is deleted before the failure is returned, so the
     * queue's next attempt starts clean.
     */
    suspend fun download(
        videoId: String,
        sink: java.io.File,
        onProgress: (written: Long, total: Long) -> Unit = { _, _ -> },
    ): Result<Unit> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        var failure: StreamFailure? = null
        for (attempt in 0..1) {
            val stream = resolver.resolve(videoId, preferProgressive = true)
                .getOrElse { return@withContext Result.failure(it) }
            if (stream.url.isBlank()) {
                return@withContext Result.failure(StreamFailure.NoPlayableStream("no direct url"))
            }
            try {
                fetchTo(stream, sink, onProgress)
                return@withContext Result.success(Unit)
            } catch (e: StreamFailure) {
                failure = e
                runCatching { if (sink.exists()) sink.delete() }
                if (!e.tokenProblem || attempt == 1) return@withContext Result.failure(e)
                tokens.invalidate()
                resolver.forget(videoId)
            }
        }
        Result.failure(failure ?: StreamFailure.Offline())
    }

    /** One HTTP transfer, reported as it lands. Redirects are followed by the connection itself. */
    private fun fetchTo(
        stream: ResolvedAudio,
        sink: java.io.File,
        onProgress: (Long, Long) -> Unit,
    ) {
        val connection = (java.net.URL(stream.url).openConnection() as java.net.HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            stream.headers.forEach { (key, value) -> setRequestProperty(key, value) }
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw httpFailure(code, stream)
            val total = connection.contentLengthLong
            sink.parentFile?.mkdirs()
            sink.outputStream().use { out ->
                connection.inputStream.use { input ->
                    val buffer = ByteArray(64 * 1024)
                    var written = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        out.write(buffer, 0, read)
                        written += read
                        onProgress(written, total)
                    }
                }
            }
        } catch (e: java.io.IOException) {
            throw if (hasNetwork()) {
                StreamFailure.RequestFailed(e.javaClass.simpleName, e)
            } else {
                StreamFailure.Offline(e)
            }
        } finally {
            connection.disconnect()
        }
    }

    /** What an HTTP status means for a download: ours to fix, the track's, or the network's. */
    private fun httpFailure(code: Int, stream: ResolvedAudio): StreamFailure = when (code) {
        401, 403 -> StreamFailure.TokenRejected()
        404, 410 -> StreamFailure.Gone("http $code")
        408 -> StreamFailure.RequestFailed("http 408")
        429 -> StreamFailure.Restricted("rate limited")
        in 500..599 -> StreamFailure.RequestFailed("http $code")
        else -> StreamFailure.ClientRejected(stream.client, "http $code")
    }

    suspend fun close() {
        resolver.clear()
        tokens.close()
        client.close()
    }

    companion object {
        /** Our own scheme: a MediaItem carries an id, the signed url is resolved when it opens. */
        const val SCHEME = "nagham-stream"
        private const val RESOLVE_TIMEOUT_MS = 30_000L
        private const val CONNECT_TIMEOUT_MS = 20_000
        private const val READ_TIMEOUT_MS = 30_000
    }
}
