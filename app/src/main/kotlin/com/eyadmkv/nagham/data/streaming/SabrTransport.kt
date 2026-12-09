package com.eyadmkv.nagham.data.streaming

/**
 * The seam between the library's SABR transport and the player.
 *
 * SABR is not a url. It is a byte stream that a session serves from a media time, and the player
 * asks for bytes, so [SabrSession.open] takes a time and hands back something the data source can
 * pull chunks from. Nothing here mentions the library, which is why the data source can be read
 * and tested without it.
 *
 * This path exists because YouTube Music serves a large share of tracks only over SABR. Asking
 * extraction for a plain url leaves those tracks unplayable, so the player speaks SABR when the
 * response carries a session, and falls back to a url when it does not.
 */
interface SabrSession {
    val mimeType: String
    val durationMs: Long
    val contentLengthBytes: Long?

    /** Bits per second, used only to place a seek before the stream says where it is. */
    val bitrateBps: Long

    /** A chunk stream starting at or before [startMs]. */
    fun open(startMs: Long): SabrChunkSource
}

interface SabrChunkSource {
    /**
     * The next chunk of the byte stream. Throws [StreamFailure], including at the end of the
     * track: a SABR stream has no clean end marker the player can act on.
     */
    suspend fun next(): SabrChunkData

    /** Stops the session. Safe to call twice. */
    fun close()
}

data class SabrChunkData(
    val bytes: ByteArray,
    /** Absolute byte offset of this chunk in the media stream. */
    val startRange: Long,
    val startMs: Long?,
    val isInitialization: Boolean,
)

/**
 * Where to restart a SABR session for a byte position.
 *
 * Every chunk announces the (byte, time) pair it starts at, so the map fills in as the track plays
 * and a position inside a known chunk restarts exactly there. A position nobody has seen is
 * estimated from the average bitrate, deliberately a little early: starting early only costs a
 * forward skip, starting late leaves a hole the parser cannot read.
 */
class SabrByteClock(private val bitrateBps: Long) {

    private val seen = ArrayList<Pair<Long, Long>>(CAPACITY)

    /** Records where a chunk started. Out-of-order and repeated ranges are ignored. */
    fun note(startRange: Long, startMs: Long?) {
        if (startMs == null || startMs < 0L || startRange < 0L) return
        if (seen.isNotEmpty() && startRange <= seen.last().first) return
        if (seen.size == CAPACITY) seen.removeAt(0)
        seen.add(startRange to startMs)
    }

    /** The media time to ask a new session for, so that it covers [positionBytes]. */
    fun startMsFor(positionBytes: Long): Long {
        if (positionBytes <= 0L) return 0L
        val known = seen.lastOrNull { it.first <= positionBytes }
        if (known != null) return known.second
        if (bitrateBps <= 0L) return 0L
        val estimate = positionBytes * 8_000L / bitrateBps
        return (estimate - MARGIN_MS).coerceAtLeast(0L)
    }

    private companion object {
        const val CAPACITY = 64
        const val MARGIN_MS = 1_500L
    }
}
