package com.eyadmkv.nagham.data.streaming

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The one place that turns a video id into a playable URL.
 *
 * Three rules, in the order they matter:
 *
 * 1. **Single flight.** Ten rows of a search result, a queue restored on launch and a prefetch all
 *    ask for the same id. One extraction goes out; everyone waits on it. A second request for an
 *    id already in flight never starts a second extraction.
 * 2. **Expiry-aware cache.** A signed URL is reused while it has time left on it, with a skew so a
 *    stream that is about to expire is re-resolved before the player reaches it, not during.
 * 3. **Per-client failure memory.** A profile that just refused is skipped for a while, so the
 *    ladder does not spend a request per track on a client that is currently broken. The memory is
 *    in this process and time-boxed; nothing here is written to the database.
 *
 * A failure is returned, not thrown, so a caller can show a row as "needs a retry" without
 * treating it as a crashed request.
 */
class StreamResolver(
    private val source: StreamSource,
    private val scope: CoroutineScope,
    private val clock: () -> Long = System::currentTimeMillis,
    /** Re-resolve this long before a URL's stated expiry. */
    private val freshnessSkewMs: Long = 60_000L,
    /** How long a removed or unplayable track is remembered before it is re-checked. */
    private val forgottenAfterMs: Long = 10L * 60_000L,
    /** How long a profile that refused is skipped. */
    private val clientCooldownMs: Long = 5L * 60_000L,
    /** Extra attempts with the refused profile excluded, on top of the first one. */
    private val clientRetries: Int = 1,
) {

    private class Cached(val audio: ResolvedAudio, val usableUntilMs: Long)

    private val mutex = Mutex()
    private val inFlight = HashMap<String, Deferred<Result<ResolvedAudio>>>()
    private val cache = HashMap<String, Cached>()
    private val refusedClients = HashMap<String, Long>()
    private val forgotten = HashMap<String, Long>()

    /**
     * Resolve [videoId] to a playable stream, joining an identical request already in flight.
     *
     * [preferProgressive] skips the SABR attempt. It is set for an id whose SABR session already
     * failed on this device, so the retry costs one request instead of repeating the same failure.
     */
    suspend fun resolve(videoId: String, preferProgressive: Boolean = false): Result<ResolvedAudio> {
        require(videoId.isNotBlank()) { "empty video id" }

        cachedNow(videoId)?.let { return Result.success(it) }

        val key = if (preferProgressive) "$videoId\u0000direct" else videoId
        val attempt = mutex.withLock {
            inFlight[key] ?: scope.async { extract(videoId, preferProgressive) }.also { inFlight[key] = it }
        }
        return try {
            attempt.await()
        } finally {
            // Whoever is last to leave clears the slot, so a completed failure does not pin memory
            // and the next ask starts a fresh attempt.
            mutex.withLock {
                if (attempt.isCompleted && inFlight[key] === attempt) inFlight.remove(key)
            }
        }
    }

    /** Drop one id, for example after the player itself reported a 403 mid-track. */
    suspend fun forget(videoId: String) {
        mutex.withLock { cache.remove(videoId) }
    }

    /** Drop everything. Called when the attestation is renewed or the account changes. */
    suspend fun clear() {
        mutex.withLock {
            cache.clear()
            refusedClients.clear()
            forgotten.clear()
        }
    }

    private suspend fun cachedNow(videoId: String): ResolvedAudio? {
        val now = clock()
        return mutex.withLock {
            val hit = cache[videoId] ?: return@withLock null
            val stillFresh = hit.usableUntilMs - freshnessSkewMs > now
            if (!stillFresh) cache.remove(videoId)
            if (stillFresh) hit.audio else null
        }
    }

    private suspend fun extract(videoId: String, preferProgressive: Boolean): Result<ResolvedAudio> {
        val now = clock()
        var excluded: Set<String>
        mutex.withLock {
            val until = forgotten[videoId]
            if (until != null && until > now) {
                return Result.failure(StreamFailure.Gone("remembered unavailable until $until"))
            }
            forgotten.remove(videoId)
            refusedClients.entries.removeAll { it.value <= now }
            excluded = refusedClients.keys.toSet()
        }

        var last: StreamFailure? = null

        repeat(clientRetries + 1) {
            val outcome = try {
                source.extract(videoId, excluded, preferProgressive)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                val failure = error.toStreamFailure()
                last = failure
                if (failure is StreamFailure.ClientRejected) {
                    // Skip this profile for a while and try the ladder once more without it.
                    noteRefused(failure.client, clock())
                    excluded = excluded + failure.client
                } else {
                    return rememberFailure(videoId, failure)
                }
                return@repeat
            }

            rememberResolved(videoId, outcome)
            return Result.success(outcome)
        }

        return rememberFailure(videoId, StreamFailure.Exhausted(last))
    }

    private suspend fun rememberResolved(videoId: String, audio: ResolvedAudio) {
        val now = clock()
        mutex.withLock {
            cache[videoId] = Cached(audio, audio.usableUntil(now))
            forgotten.remove(videoId)
        }
    }

    private suspend fun rememberFailure(videoId: String, failure: StreamFailure): Result<ResolvedAudio> {
        val now = clock()
        mutex.withLock {
            when {
                failure is StreamFailure.ClientRejected -> refusedClients[failure.client] = now + clientCooldownMs
                failure.forgetsQuickly -> forgotten[videoId] = now + forgottenAfterMs
                else -> Unit
            }
        }
        return Result.failure(failure)
    }

    private suspend fun noteRefused(client: String, now: Long) {
        mutex.withLock { refusedClients[client] = now + clientCooldownMs }
    }
}

/**
 * The extraction itself, behind an interface so the resolver above can be tested without a
 * network, and so the library adapter is one swappable file.
 */
fun interface StreamSource {
    /**
     * @param excludedClients profiles the resolver wants skipped this time.
     * @param preferProgressive skip the SABR attempt for an id whose session already failed here.
     * @throws StreamFailure when nothing playable came back.
     */
    suspend fun extract(
        videoId: String,
        excludedClients: Set<String>,
        preferProgressive: Boolean,
    ): ResolvedAudio
}
