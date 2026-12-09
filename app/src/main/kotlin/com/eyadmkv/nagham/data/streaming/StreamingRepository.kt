package com.eyadmkv.nagham.data.streaming

import android.content.Context
import android.net.Uri
import com.eyadmkv.nagham.data.model.Track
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
    private val client = InnerTubeStreamClient(InnerTubeTokenProvider(tokens))
    private val resolver = StreamResolver(client, scope)

    // ---------------------------------------------------------------- reading

    suspend fun search(query: String, continuation: String? = null): Result<RemotePage> =
        runCatching { client.search(query, continuation) }
            .recoverCatching { throw it.toStreamFailure() }

    suspend fun browse(browseId: String, continuation: String? = null): Result<RemotePage> =
        runCatching { client.browse(browseId, continuation) }
            .recoverCatching { throw it.toStreamFailure() }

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

    suspend fun close() {
        resolver.clear()
        tokens.close()
        client.close()
    }

    companion object {
        /** Our own scheme: a MediaItem carries an id, the signed url is resolved when it opens. */
        const val SCHEME = "nagham-stream"
        private const val RESOLVE_TIMEOUT_MS = 30_000L
    }
}
