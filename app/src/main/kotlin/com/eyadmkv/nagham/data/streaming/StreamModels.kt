package com.eyadmkv.nagham.data.streaming

/**
 * Streaming models and the failure taxonomy.
 *
 * Nothing in this file touches Android, the network library or the player. The resolver and the
 * token service are written against these types so the rules that matter (what may be cached, what
 * may be remembered, what is retryable) are plain Kotlin and covered by unit tests.
 *
 * The taxonomy exists because a login wall, a regional block and a deleted video look alike in a
 * stack trace and mean opposite things to the person holding the phone:
 *
 *  - a token problem is ours to fix and worth retrying in a second;
 *  - a restriction or a removal is the track's, and re-checking it next week costs one request;
 *  - "unavailable" is never a permanent state of a song (docs/ARCHITECTURE.md: the library is the
 *    source of truth, a failed stream is not). It is remembered in memory, for minutes, and is
 *    never written to the database.
 */
data class RemoteSong(
    val videoId: String,
    val title: String,
    val artist: String,
    val album: String?,
    val durationMs: Long,
    val thumbnailUrl: String?,
    /**
     * The album's own browse id, when the row linked one. A search row usually does; a row on an
     * album page usually does not, because the album is the page it is already on.
     */
    val albumId: String? = null,
)

data class RemotePage(
    val songs: List<RemoteSong>,
    val continuation: String? = null,
    /**
     * The artist, album and playlist rows the same response carried, in page order.
     *
     * A search page is a mixed shelf: songs, then the artists, albums and playlists that
     * matched. The song list above is what the player can queue; this list is what the
     * screen can open, and what a search is allowed to remember as a recent entity.
     */
    val browse: List<RemoteBrowse> = emptyList(),
    /**
     * The page's titled shelves, in page order: an artist's albums, singles, videos, related
     * artists, each under the title YouTube gave it. A search page has none; an artist page is
     * mostly these.
     */
    val sections: List<RemoteSection> = emptyList(),
    /**
     * The artist page's own numbers, as YouTube states them in the page header: the channel's
     * subscribers ("7.56 مليون") and its monthly listeners ("‫50.9 مليون مشاهد شهريًا"). Both
     * arrive in the language the request asked for, so they are drawn as they come rather than
     * counted and phrased here.
     */
    val subscriberText: String? = null,
    val listenersText: String? = null,
    /** The artist's own words about themselves, when the page header carries them. */
    val description: String? = null,
    /**
     * The artist the page itself credits, when its header names one.
     *
     * An album page states it once, in the header, and never on a track row: its rows carry the
     * title and the play count and nothing else. So this is the only artist an album page has, and
     * a row with no artist of its own is drawn with this one.
     */
    val pageArtist: String? = null,
)

/**
 * One titled shelf on a page, with the rows it draws.
 *
 * The title is YouTube's own ("Albums", "Singles and EPs", "Fans might also like"), so it is
 * drawn as it comes rather than translated or renamed.
 */
data class RemoteSection(
    val title: String,
    val items: List<RemoteBrowse>,
)

/**
 * A row in a search or browse response that opens a page rather than playing a track:
 * an artist channel, an album, a playlist.
 */
data class RemoteBrowse(
    /** The browse id: `UC…` for an artist, `MPRE…` for an album, `VL…` for a playlist. */
    val id: String,
    val title: String,
    /** The row's own second line, verbatim ("Artist", "Album · …", "Playlist · …"). */
    val subtitle: String,
    val thumbnailUrl: String?,
    val kind: BrowseKind,
)

enum class BrowseKind { ARTIST, ALBUM, PLAYLIST, OTHER }

/** A resolved audio stream, ready to hand to the player. */
data class ResolvedAudio(
    val videoId: String,
    val url: String,
    val headers: Map<String, String> = emptyMap(),
    val mimeType: String? = null,
    val bitrateKbps: Int? = null,
    /** Epoch millis after which the signed URL stops working, or null when the response did not say. */
    val expiresAtMs: Long? = null,
    /** Which extraction profile produced it, for the per-client failure memory. */
    val client: String = "",
    /**
     * Set when the audio only exists over SABR, in which case [url] is empty and the player pulls
     * bytes from this session instead. See SabrTransport.kt.
     */
    val sabr: SabrSession? = null,
) {
    /**
     * A URL with no stated expiry is treated as good for [ASSUMED_LIFETIME_MS]. The signed URLs
     * YouTube hands out last about six hours; assuming less only costs a re-resolve.
     */
    fun usableUntil(nowMs: Long): Long = expiresAtMs ?: (nowMs + ASSUMED_LIFETIME_MS)

    /** True when the player has to pull the audio through a SABR session rather than a url. */
    val isSabr: Boolean get() = sabr != null

    companion object {
        const val ASSUMED_LIFETIME_MS: Long = 30L * 60L * 1000L
    }
}

/**
 * Why a stream could not be played. Every branch says whether retrying can help and whether the
 * reason belongs to the track at all.
 */
sealed class StreamFailure(message: String, cause: Throwable? = null) : Exception(message, cause) {

    /** No network, DNS failure, timeout. Retry when the connection is back. */
    class Offline(cause: Throwable? = null) : StreamFailure("offline", cause)

    /**
     * YouTube wants a sign-in or a fresh attestation. Not the track's fault: the token service
     * mints and the resolver tries again.
     */
    class TokenRequired(cause: Throwable? = null) : StreamFailure("token required", cause)

    /** A token was minted and refused. The cached token is dropped before the retry. */
    class TokenRejected(cause: Throwable? = null) : StreamFailure("token rejected", cause)

    /**
     * The request reached YouTube and came back with something that is not a network problem: an
     * unparseable body, an unexpected status, a refusal nobody typed. It is retryable, and it is
     * never "you have no connection": that sentence is only for a device with no network.
     */
    class RequestFailed(val reason: String? = null, cause: Throwable? = null) :
        StreamFailure("request failed: ${reason ?: "unknown"}", cause)

    /** Age gate, region, or a rights holder. Re-checked later, never cached as a song state. */
    class Restricted(val reason: String? = null) : StreamFailure("restricted: ${reason ?: "unknown"}")

    /** Deleted, private, or a video id that no longer exists. Remembered briefly, in memory. */
    class Gone(val reason: String? = null) : StreamFailure("gone: ${reason ?: "unknown"}")

    /** Extraction succeeded but produced nothing this player can play (for example SABR-only). */
    class NoPlayableStream(val reason: String? = null) : StreamFailure("no playable stream: ${reason ?: "unknown"}")

    /** One extraction profile refused. Remembered per profile so the next attempt skips it. */
    class ClientRejected(val client: String, val reason: String? = null) :
        StreamFailure("client $client rejected: ${reason ?: "unknown"}")

    /** Every profile in the ladder failed. [last] is what the final one said. */
    class Exhausted(val last: StreamFailure?) : StreamFailure("every client failed", last)

    /** Retrying the same request in a moment can change the answer. */
    val retryable: Boolean
        get() = when (this) {
            is Offline, is RequestFailed, is TokenRequired, is TokenRejected, is ClientRejected -> true
            is Restricted, is Gone, is NoPlayableStream, is Exhausted -> false
        }

    /** True when the fix is a fresh attestation rather than a different track. */
    val tokenProblem: Boolean
        get() = this is TokenRequired || this is TokenRejected

    /**
     * True when the answer should be forgotten quickly rather than held. A removal is not a
     * property of the song, so it is re-checked; a restriction is re-checked too, just less often.
     */
    val forgetsQuickly: Boolean
        get() = this is Gone || this is NoPlayableStream || this is ClientRejected
}

/**
 * Turns whatever the extraction adapter threw into one of the branches above.
 *
 * A generic throwable is NOT offline. Mapping everything to [StreamFailure.Offline] is what made a
 * failed search on a phone with full signal say "this needs a connection", which is the one thing
 * that message must never mean. Offline is only built where the code knows the network is gone.
 */
fun Throwable.toStreamFailure(): StreamFailure = when (this) {
    is StreamFailure -> this
    else -> StreamFailure.RequestFailed(this::class.java.simpleName, this)
}
