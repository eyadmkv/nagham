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
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import java.io.IOException

/**
 * The only file that knows the streaming library exists.
 *
 * Everything above it (resolver, token service, player) talks to [StreamSource] and the models in
 * StreamModels.kt, so a library change, or a second backend, is a change here and nowhere else.
 *
 * Reading and searching need no attestation; extraction does. That split is why the token service
 * is a separate component: browse and search keep working while the minter is warming up, broken
 * or deliberately off.
 */
class InnerTubeStreamClient(
    private val tokens: TokenProvider,
    private val locale: () -> String = { "ar" },
) : StreamSource, AutoCloseable {

    private val http: HttpClient = HttpClient(OkHttp)

    private val innerTube: InnerTube = InnerTube(httpClient = http)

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

    // ---------------------------------------------------------------- reading

    /** Search songs. Throws [StreamFailure]; the caller decides what to show. */
    suspend fun search(query: String, continuation: String? = null): RemotePage {
        if (query.isBlank()) return RemotePage(emptyList())
        val text = request {
            val response = innerTube.search(
                client = YouTubeClient.WEB_REMIX,
                query = query,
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

    override suspend fun extract(videoId: String, excludedClients: Set<String>): ResolvedAudio {
        val stream = request {
            extractor.extract(
                videoId = videoId,
                hints = HINTS,
                excludedClients = excludedClients,
                audioQuality = AudioQuality.HIGH,
            )
        } ?: throw StreamFailure.NoPlayableStream("extraction returned nothing")

        return stream.toResolved(videoId)
    }

    override fun close() {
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
    } catch (cancellation: kotlinx.coroutines.CancellationException) {
        throw cancellation
    } catch (failure: StreamFailure) {
        throw failure
    } catch (io: IOException) {
        throw StreamFailure.Offline(io)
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
        return StreamFailure.Offline(error)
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
        429 -> StreamFailure.Restricted("rate limited")
        in 500..599 -> StreamFailure.Offline()
        else -> StreamFailure.Restricted("http $status")
    }

    /**
     * The audio URL a progressive player can actually open. SABR-only responses are reported as
     * unplayable rather than handed to ExoPlayer as an empty URI.
     */
    private fun ExtractedStream.toResolved(videoId: String): ResolvedAudio {
        if (audioUrl.isBlank()) {
            throw StreamFailure.NoPlayableStream(if (sabrBootstrap != null) "sabr only" else "empty url")
        }
        // A SABR result carries "sabr://<id>" as a placeholder and a bootstrap instead of a url.
        // Handing that to the player fails later, with a confusing error; it is not playable here.
        if (audioUrl.startsWith("sabr://") || sabrBootstrap != null) {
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

    private companion object {
        /**
         * Only the transports a plain Media3 player can open. SABR is excluded on purpose: it
         * needs its own data source, and asking for it would return a stream this app cannot
         * play. Bounded-range and progressive are on, so extraction is not narrowed to one
         * profile.
         */
        val HINTS: ContentHints = ContentHints(wantVideo = false).withStreamCapabilities(
            allowHls = true,
            allowSabr = false,
            allowBoundedRange = true,
            allowProgressive = true,
        )
    }
}
