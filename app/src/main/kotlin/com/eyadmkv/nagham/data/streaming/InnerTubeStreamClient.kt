package com.eyadmkv.nagham.data.streaming

import com.metrolist.innertubex.InnerTube
import com.metrolist.innertubex.cipher.PlayerConfigRepository
import com.metrolist.innertubex.cipher.RemotePlayerConfigStore
import com.metrolist.innertubex.cipher.YouTubeCipherService
import com.metrolist.innertubex.extraction.AudioQuality
import com.metrolist.innertubex.extraction.ContentHints
import com.metrolist.innertubex.extraction.ExtractedStream
import com.metrolist.innertubex.extraction.InnerTubeExtractor
import com.metrolist.innertubex.extraction.StreamResolveException
import com.metrolist.innertubex.extraction.TokenProvider
import com.metrolist.innertubex.extraction.YtConfigParserImpl
import com.metrolist.innertubex.models.YouTubeClient
import com.metrolist.innertubex.sabr.ExperimentalSabrApi
import com.metrolist.innertubex.sabr.SabrAudioStream
import com.metrolist.innertubex.sabr.SabrBootstrap
import com.metrolist.innertubex.sabr.SabrChunk
import com.metrolist.innertubex.sabr.SabrFailureKind
import com.metrolist.innertubex.sabr.SabrProtocolException
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import java.io.IOException
import java.io.InterruptedIOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The only file that knows the streaming library exists.
 *
 * Everything above it (resolver, token service, player) talks to [StreamSource] and the models in
 * StreamModels.kt, so a library change, or a second backend, is a change here and nowhere else.
 *
 * Reading and searching need no attestation; extraction does. That split is why the token service
 * is a separate component: browse and search keep working while the minter is warming up, broken
 * or deliberately off.
 *
 * Two transports, tried in this order:
 *
 * 1. **SABR.** YouTube Music serves most audio this way, and the library hands back a session
 *    rather than a url. The player pulls bytes from it through SabrAudioDataSource.
 * 2. **A plain url** (progressive or HLS). Tried when SABR produced nothing, or first when this id
 *    already failed over SABR on this device.
 */
class InnerTubeStreamClient(
    private val tokens: TokenProvider,
    private val locale: () -> String = { "ar" },
    /**
     * The quality the extractor is asked for. A provider rather than a value so a change in
     * settings applies to the next track without rebuilding the client, and HIGH by default so
     * the behaviour is what it was before the setting existed.
     */
    private val quality: () -> AudioQuality = { AudioQuality.HIGH },
    /**
     * Whether the device has a usable network right now. Only used to tell "no connection" apart
     * from "the request failed": the first is the device's, the second is ours to retry.
     */
    private val hasNetwork: () -> Boolean = { true },
) : StreamSource, AutoCloseable {

    /**
     * The library sends every request body as a `@Serializable` object (`SearchBody`,
     * `PlayerBody`, ...). ktor can only serialize one when a content converter is installed, so a
     * bare engine client throws "Fail to prepare request body for sending" inside the send
     * pipeline before a byte leaves the phone - which is why every search and every streamed
     * track failed on 1.0.18, the first release with streaming on by default.
     */
    private val http: HttpClient = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            // YouTube adds fields without warning; an unknown key is not a failure.
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
    }

    // Every title on a page is YouTube's own words. Asked for in English, a page comes back with
    // "Albums" and "Artist" printed on an Arabic screen; the language of the request is what fixes
    // that, not a translation on this side. The app speaks Arabic, so it asks for Arabic.
    private val innerTube: InnerTube = InnerTube(httpClient = http).apply {
        locale = com.metrolist.innertubex.models.YouTubeLocale(gl = "EG", hl = "ar")
    }

    private val configStore: RemotePlayerConfigStore = RemotePlayerConfigStore(
        httpClient = http,
        repository = PlayerConfigRepository.disabled(),
    )

    private val cipher: YouTubeCipherService = YouTubeCipherService(http, configStore)

    private val extractor: InnerTubeExtractor = InnerTubeExtractor(
        configParser = YtConfigParserImpl(http, innerTube, configStore, cipherService = cipher),
        cipherService = cipher,
        innerTube = innerTube,
        tokenProvider = tokens,
    )

    /** Chunk streams run here, off the player's loading thread. */
    private val streamScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // ---------------------------------------------------------------- reading

    /** Search songs. Throws [StreamFailure]; the caller decides what to show. */
    suspend fun search(
        query: String,
        params: String? = null,
        continuation: String? = null,
    ): RemotePage {
        if (query.isBlank()) return RemotePage(emptyList())
        val text = request {
            val response = innerTube.search(
                client = YouTubeClient.WEB_REMIX,
                query = query,
                params = params,
                continuation = continuation,
                // Anonymous browsing is the default; sign-in stays optional and off until a
                // session exists. docs/RELEASING.md carries the account risk.
                setLogin = false,
            )
            if (!response.status.isSuccess()) {
                throw failureFor(response.status.value, null)
            }
            response.bodyAsText()
        }
        return MusicShelfParser.parse(text)
    }

    /** Browse a YouTube Music id (artist channel, album playlist, or a browse endpoint). */
    suspend fun browse(browseId: String, continuation: String? = null): RemotePage {
        val text = request {
            val response = innerTube.browse(
                client = YouTubeClient.WEB_REMIX,
                browseId = browseId,
                continuation = continuation,
                setLogin = false,
            )
            if (!response.status.isSuccess()) {
                throw failureFor(response.status.value, null)
            }
            response.bodyAsText()
        }
        return MusicShelfParser.parse(text)
    }

    // ------------------------------------------------------------- extraction

    override suspend fun extract(
        videoId: String,
        excludedClients: Set<String>,
        preferProgressive: Boolean,
    ): ResolvedAudio {
        if (!preferProgressive) {
            sabrOrNull(videoId, excludedClients)?.let { return it }
        }
        return progressive(videoId, excludedClients)
    }

    /**
     * One extraction asking for SABR. Returns null when the response had no session and no url
     * this player can open, so the caller can try the plain path; a restriction or a removal is
     * thrown, because those are the track's and a second request will say the same thing.
     */
    private suspend fun sabrOrNull(videoId: String, excludedClients: Set<String>): ResolvedAudio? {
        val stream = try {
            extractor.extract(
                videoId = videoId,
                hints = SABR_HINTS,
                excludedClients = excludedClients,
                audioQuality = quality(),
            )
        } catch (restriction: StreamFailure.Restricted) {
            throw restriction
        } catch (gone: StreamFailure.Gone) {
            throw gone
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Throwable) {
            // SABR is the experimental path. A url is still worth one request.
            return null
        } ?: return null

        stream.toSabrResolved(videoId)?.let { return it }
        // The same response may still carry a url; use it rather than paying for a second request.
        return runCatching { stream.toResolved(videoId) }.getOrNull()
    }

    private suspend fun progressive(videoId: String, excludedClients: Set<String>): ResolvedAudio {
        val stream = request {
            extractor.extract(
                videoId = videoId,
                hints = DIRECT_HINTS,
                excludedClients = excludedClients,
                audioQuality = quality(),
            )
        } ?: throw StreamFailure.NoPlayableStream("extraction returned nothing")

        return stream.toResolved(videoId)
    }

    override fun close() {
        streamScope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
        runCatching { http.close() }
    }

    // ---------------------------------------------------------------- helpers

    /**
     * One place that turns the library's errors into the taxonomy. A 403 or a login-required body
     * is a token problem; a 404 or a "video unavailable" body is the track's; no socket is ours to
     * retry.
     */
    private suspend fun <T> request(block: suspend () -> T): T = try {
        block()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (failure: StreamFailure) {
        throw failure
    } catch (io: IOException) {
        throw if (hasNetwork()) {
            StreamFailure.RequestFailed(io.javaClass.simpleName, io)
        } else {
            StreamFailure.Offline(io)
        }
    } catch (error: Throwable) {
        throw classify(error)
    }

    /**
     * The library already says why, in a typed reason, so nothing here parses an error message.
     * UNKNOWN is treated as a token problem: it is the one bucket a bot check lands in, and
     * treating it as retryable can never mark a playable track as dead.
     */
    private fun classify(error: Throwable): StreamFailure {
        if (error is StreamResolveException) {
            return when (error.reason) {
                StreamResolveException.Reason.NO_PLAYABLE_STREAM -> StreamFailure.NoPlayableStream(error.message)
                StreamResolveException.Reason.EXPLICIT_UNSUPPORTED -> StreamFailure.Restricted("explicit")
                StreamResolveException.Reason.AGE_RESTRICTED -> StreamFailure.Restricted("age")
                StreamResolveException.Reason.UNAVAILABLE -> StreamFailure.Gone(error.message)
                StreamResolveException.Reason.NO_MUSIC_VIDEO -> StreamFailure.Gone("no music video")
                StreamResolveException.Reason.NETWORK ->
                    if (looksLikeBotCheck(error)) StreamFailure.TokenRequired(error) else StreamFailure.Offline(error)
                StreamResolveException.Reason.UNKNOWN -> StreamFailure.TokenRequired(error)
            }
        }
        return StreamFailure.RequestFailed(error.javaClass.simpleName, error)
    }

    /**
     * A refused bot check arrives as a network-shaped failure, so the cause is inspected once,
     * here, and only to tell "no socket" apart from "YouTube said no".
     */
    private fun looksLikeBotCheck(error: Throwable): Boolean {
        var cause: Throwable? = error.cause
        var depth = 0
        while (cause != null && depth < 4) {
            val text = "${cause::class.simpleName}: ${cause.message.orEmpty()}".lowercase()
            if ("403" in text || "forbidden" in text || "login" in text || "sign in" in text ||
                "bot" in text || "po token" in text || "potoken" in text || "attestation" in text
            ) {
                return true
            }
            cause = cause.cause
            depth++
        }
        return false
    }

    private fun failureFor(status: Int, body: String?): StreamFailure = when (status) {
        400, 401, 403 -> StreamFailure.TokenRequired()
        404 -> StreamFailure.Gone(body)
        410 -> StreamFailure.Gone(body)
        408 -> StreamFailure.RequestFailed("http 408")
        429 -> StreamFailure.Restricted("rate limited")
        in 500..599 -> StreamFailure.RequestFailed("http $status")
        else -> StreamFailure.Restricted("http $status")
    }

    /** The audio url a plain data source can open, for the responses that carry one. */
    private fun ExtractedStream.toResolved(videoId: String): ResolvedAudio {
        if (audioUrl.isBlank()) {
            throw StreamFailure.NoPlayableStream(if (sabrBootstrap != null) "sabr only" else "empty url")
        }
        if (audioUrl.startsWith("sabr://")) {
            throw StreamFailure.NoPlayableStream("sabr only")
        }
        if (requireBoundedRange && rangeChunkSizeBytes <= 0L) {
            throw StreamFailure.NoPlayableStream("bounded range without a chunk size")
        }
        return ResolvedAudio(
            videoId = videoId,
            url = audioUrl,
            headers = headers,
            mimeType = mimeType,
            bitrateKbps = bitrate?.let { it / 1000 },
            expiresAtMs = expiresAt?.toEpochMilliseconds(),
            client = if (clientName.isBlank()) profileId else clientName,
        )
    }

    /** The SABR session, when extraction returned one. */
    @OptIn(ExperimentalSabrApi::class)
    private fun ExtractedStream.toSabrResolved(videoId: String): ResolvedAudio? {
        val session = sabrBootstrap ?: return null
        return ResolvedAudio(
            videoId = videoId,
            url = "",
            mimeType = session.mimeType,
            bitrateKbps = bitrate?.takeIf { it > 0 }?.div(1000),
            client = if (clientName.isBlank()) profileId else clientName,
            sabr = LibrarySabrSession(session, http, streamScope),
        )
    }

    private companion object {
        /**
         * SABR first, with a url allowed in the same response so a track that has one is not
         * refused for lack of a session.
         */
        val SABR_HINTS: ContentHints = ContentHints(wantVideo = false, sabrFirst = true)
            .withStreamCapabilities(
                allowHls = true,
                allowSabr = true,
                allowBoundedRange = true,
                allowProgressive = true,
            )

        /** The plain path: only transports a url-based data source can open. */
        val DIRECT_HINTS: ContentHints = ContentHints(wantVideo = false)
            .withStreamCapabilities(
                allowHls = true,
                allowSabr = false,
                allowBoundedRange = true,
                allowProgressive = true,
            )
    }
}

/**
 * One SABR session, adapted to [SabrSession].
 *
 * The library serves chunks as a flow and the player pulls them one at a time from its own
 * thread, so each open runs a collector that feeds a small channel. Two chunks of slack is enough
 * to hide a round trip without buffering a whole track in memory.
 */
@OptIn(ExperimentalSabrApi::class)
private class LibrarySabrSession(
    private val bootstrap: SabrBootstrap,
    private val http: HttpClient,
    private val scope: CoroutineScope,
) : SabrSession {

    override val mimeType: String get() = bootstrap.mimeType

    override val durationMs: Long get() = bootstrap.durationMs

    override val contentLengthBytes: Long? get() = bootstrap.contentLengthBytes

    override val bitrateBps: Long
        get() {
            val bytes = bootstrap.contentLengthBytes ?: return 0L
            val duration = bootstrap.durationMs
            if (bytes <= 0L || duration <= 0L) return 0L
            return (bytes * 8_000L / duration).coerceAtLeast(1L)
        }

    override fun open(startMs: Long): SabrChunkSource =
        LibraryChunkSource(bootstrap, http, scope, startMs)
}

@OptIn(ExperimentalSabrApi::class)
private class LibraryChunkSource(
    bootstrap: SabrBootstrap,
    http: HttpClient,
    scope: CoroutineScope,
    startMs: Long,
) : SabrChunkSource {

    private val chunks = Channel<SabrChunk>(capacity = 2)

    /** Where the stream is, as far as the library's own buffering logic is concerned. */
    @Volatile
    private var positionMs: Long = startMs

    private val job = scope.launch {
        try {
            SabrAudioStream(
                httpClient = http,
                bootstrap = bootstrap,
                maxRequestsWithoutProgress = 2,
                playbackPositionMs = { positionMs },
                initialPlayerTimeMs = startMs,
            ).chunks().collect { chunk ->
                positionMs = chunk.startMs ?: positionMs
                chunks.send(chunk)
            }
            chunks.close()
        } catch (cancellation: CancellationException) {
            chunks.close()
            throw cancellation
        } catch (error: Throwable) {
            chunks.close(error.asStreamFailure())
        }
    }

    override suspend fun next(): SabrChunkData {
        val received = withTimeoutOrNull(READ_TIMEOUT_MS) { chunks.receiveCatching() }
            ?: throw StreamFailure.Offline(InterruptedIOException("sabr chunk timed out"))
        received.exceptionOrNull()?.let { throw it }
        val chunk = received.getOrNull() ?: throw StreamFailure.NoPlayableStream("sabr stream ended")
        return SabrChunkData(
            bytes = chunk.data,
            startRange = chunk.startRange,
            startMs = chunk.startMs,
            isInitialization = chunk.isInitialization,
        )
    }

    override fun close() {
        chunks.close()
        job.cancel()
    }

    private companion object {
        const val READ_TIMEOUT_MS = 30_000L
    }
}

/** A SABR wire failure, in the same words as everything else. */
@OptIn(ExperimentalSabrApi::class)
private fun Throwable.asStreamFailure(): StreamFailure = when {
    this is StreamFailure -> this
    this is SabrProtocolException -> when (kind) {
        // The attestation went stale mid-track: ours to fix, so the token is dropped and the
        // stream is resolved again.
        SabrFailureKind.ATTESTATION_REQUIRED -> StreamFailure.TokenRejected(this)
        SabrFailureKind.RELOAD_PLAYER -> StreamFailure.TokenRequired(this)
        SabrFailureKind.PROTOCOL -> StreamFailure.NoPlayableStream(message)
    }
    this is IOException -> StreamFailure.Offline(this)
    else -> StreamFailure.NoPlayableStream(message)
}
