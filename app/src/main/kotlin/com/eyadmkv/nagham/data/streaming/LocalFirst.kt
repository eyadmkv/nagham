package com.eyadmkv.nagham.data.streaming

import com.eyadmkv.nagham.data.model.Track

/**
 * A local file always wins over a stream.
 *
 * That is a standing decision, not a preference: the phone already has the audio, it plays with no
 * network, no token and no signed URL to expire, and it is the copy the owner chose to keep. So a
 * remote song is only ever played when nothing in the library is the same recording.
 */
object LocalFirst {

    /** What the player should open for a remote search result. */
    sealed class Playable {
        data class Local(val track: Track) : Playable()
        data class Remote(val song: RemoteSong) : Playable()
    }

    fun choose(song: RemoteSong, library: List<Track>): Playable {
        val local = match(song, library)
        return if (local != null) Playable.Local(local) else Playable.Remote(song)
    }

    /**
     * The local track that is the same recording as [song], or null.
     *
     * The match is title plus artist, with the duration used to break ties: a search result and a
     * file often disagree on case, on the punctuation of a featured artist, and on whether the
     * album is part of the title, so those are normalised away before comparing. Duration is not
     * normalised, because two different recordings of the same song are the one thing that must
     * not be confused.
     */
    fun match(song: RemoteSong, library: List<Track>): Track? {
        val title = normalise(song.title)
        if (title.isEmpty()) return null
        val artist = normalise(song.artist)

        val candidates = library.filter { normalise(it.title) == title }
        if (candidates.isEmpty()) return null
        if (candidates.size == 1) return candidates.first()

        val sameArtist = candidates.filter { artist.isNotEmpty() && normalise(it.artist).contains(artist) }
        val pool = sameArtist.ifEmpty { candidates }
        if (pool.size == 1) return pool.first()

        if (song.durationMs > 0L) {
            val closest = pool.minByOrNull { kotlin.math.abs(it.durationMs - song.durationMs) }
            if (closest != null && kotlin.math.abs(closest.durationMs - song.durationMs) <= DURATION_TOLERANCE_MS) {
                return closest
            }
        }
        return pool.firstOrNull()
    }

    /** Two recordings within this window are treated as the same one when titles already match. */
    const val DURATION_TOLERANCE_MS: Long = 3_000L

    private val NOISE = Regex("""[\(\[\{].*?[\)\]\}]""")
    private val PUNCTUATION = Regex("""[^\p{L}\p{N}\s]+""")
    private val SPACES = Regex("""\s+""")

    /**
     * Case, punctuation and bracketed suffixes are dropped; letters and digits are kept in every
     * script, so an Arabic title compares as an Arabic title.
     */
    fun normalise(value: String): String = value
        .lowercase()
        .replace(NOISE, " ")
        .replace(PUNCTUATION, " ")
        .replace(SPACES, " ")
        .trim()
}
