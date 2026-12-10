package com.eyadmkv.nagham.data.streaming

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** What the minter hands back: one request token and one streaming token, both bound to a visitor. */
data class RawPoToken(
    val playerRequestToken: String,
    val streamingDataToken: String,
    val visitorData: String,
)

/**
 * Mints attestation tokens. The Android implementation is a hidden WebView running the BotGuard
 * interpreter; this interface is what the cache and the library adapter see.
 */
interface PoTokenMinter {
    /** @throws StreamFailure when the mint failed; never returns an empty token. */
    suspend fun mint(videoId: String, visitorData: String): RawPoToken

    /** Throw away the current attestation; the next mint starts a new one. */
    suspend fun invalidateAttestation()

    suspend fun close()
}

/**
 * The token service, as its own component.
 *
 * A token is expensive: a WebView boot, a BotGuard program, an integrity round trip. So it is
 * minted once, shared by every caller asking for the same visitor and video, and kept until it is
 * near the end of its life. A failed mint is remembered for a short while too, because retrying a
 * broken attestation in a tight loop is how a device ends up looking like a bot.
 *
 * The cache is deliberately separate from the stream cache in [StreamResolver]: a token outlives
 * the signed URL it produced, and invalidating one must not throw away the other.
 */
class TokenService(
    private val minter: PoTokenMinter,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
    private val tokenLifetimeMs: Long = 6L * 60L * 60L * 1000L,
    private val renewalSkewMs: Long = 5L * 60L * 1000L,
    /** After a failed mint, wait this long before trying the WebView again. */
    private val failureCooldownMs: Long = 60_000L,
    /**
     * How many tokens are remembered. One per track, because a token is minted for the video it
     * plays, and a long queue would otherwise hold one for every track in it for six hours.
     */
    private val maxCached: Int = 8,
) {

    private class Cached(val token: RawPoToken, val expiresAtMs: Long)

    private val mutex = Mutex()
    private val cache = HashMap<String, Cached>()
    private val inFlight = HashMap<String, Deferred<Result<RawPoToken>>>()
    private var failedUntilMs: Long = 0L

    /**
     * A token for [videoId] under [visitorData]. Joins an identical mint already in flight and
     * returns the remembered failure while its cooldown runs.
     */
    suspend fun token(videoId: String, visitorData: String): Result<RawPoToken> {
        val key = "$visitorData|$videoId"
        val now = clock()

        mutex.withLock {
            val hit = cache[key]
            if (hit != null && hit.expiresAtMs - renewalSkewMs > now) return Result.success(hit.token)
            if (hit != null) cache.remove(key)
            if (failedUntilMs > now) {
                return Result.failure(StreamFailure.TokenRequired(IllegalStateException("mint cooling down")))
            }
        }

        val attempt = mutex.withLock {
            inFlight[key] ?: scope.async { mint(videoId, visitorData) }.also { inFlight[key] = it }
        }
        return try {
            attempt.await()
        } finally {
            mutex.withLock {
                if (attempt.isCompleted && inFlight[key] === attempt) inFlight.remove(key)
            }
        }
    }

    /**
     * Called when the library or the CDN says a token was refused. Drops every token so the next
     * request mints again rather than replaying the one that was just rejected.
     */
    suspend fun invalidate() {
        mutex.withLock { cache.clear() }
        runCatching { minter.invalidateAttestation() }
    }

    suspend fun close() {
        mutex.withLock {
            cache.clear()
            inFlight.clear()
        }
        runCatching { minter.close() }
    }

    private suspend fun mint(videoId: String, visitorData: String): Result<RawPoToken> {
        val started = clock()
        val minted = try {
            minter.mint(videoId, visitorData)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Throwable) {
            // A minter that throws something other than a classified failure died for a reason we
            // cannot name; that is a token problem until it proves otherwise.
            val failure = error as? StreamFailure ?: StreamFailure.TokenRequired(error)
            mutex.withLock { failedUntilMs = clock() + failureCooldownMs }
            return Result.failure(failure)
        }

        if (minted.playerRequestToken.isBlank() || minted.streamingDataToken.isBlank()) {
            mutex.withLock { failedUntilMs = clock() + failureCooldownMs }
            return Result.failure(StreamFailure.TokenRequired(IllegalStateException("empty token")))
        }

        mutex.withLock {
            failedUntilMs = 0L
            cache["$visitorData|$videoId"] = Cached(minted, started + tokenLifetimeMs)
            if (cache.size > maxCached) {
                cache.entries
                    .sortedBy { it.value.expiresAtMs }
                    .take(cache.size - maxCached)
                    .forEach { cache.remove(it.key) }
            }
        }
        return Result.success(minted)
    }
}
