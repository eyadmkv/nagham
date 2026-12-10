package com.eyadmkv.nagham.data.lyrics

import com.eyadmkv.nagham.ui.S

/** One word inside a line, when the source carries word timings. */
data class LyricWord(
    val text: String,
    val startMs: Long,
    val endMs: Long,
    /** Where the word starts in its line's text, when the source says so. */
    val startChar: Int? = null,
)

/**
 * One line of words. A line-synced source fills only [startMs] and [text]; a word-synced source
 * also fills [words], and the screen renders those word by word (ROADMAP, lyrics §2).
 */
data class LyricLine(
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val words: List<LyricWord> = emptyList(),
) {
    val wordSynced: Boolean get() = words.isNotEmpty()
}

/**
 * Where the words came from. The badge on the lyrics screen names this, which is where a
 * provider's attribution duty is met (ROADMAP, lyrics §3).
 */
enum class LyricsSource(val id: String, val label: String, val creditUrl: String? = null) {
    Embedded("embedded", S.s242),
    Sidecar("sidecar", S.s239),
    Lrclib("lrclib", "LRCLIB", "lrclib.net"),
    LrcRed("lrc.red", "lrc.red", "lrc.red"),
    Unison("unison", "Unison", "unison.boidu.dev"),
    SimpMusic("simpmusic", "SimpMusic", "simpmusic.org"),
    Megalobiz("megalobiz", "Megalobiz", "megalobiz.com"),
    BetterLyrics("betterlyrics", "Better Lyrics", null),
    LyricsPlus("lyricsplus", "LyricsPlus", null),
    ;

    companion object {
        /** The providers in the order the listener put them, any new one slotted in place. */
        fun ordered(saved: List<LyricsSource>): List<LyricsSource> {
            val offered = entries
            val result = saved.filter { it in offered }.distinct().toMutableList()
            offered.forEachIndexed { index, source ->
                if (source in result) return@forEachIndexed
                val before = offered.subList(0, index).lastOrNull { it in result }
                result.add(before?.let { result.indexOf(it) + 1 } ?: 0, source)
            }
            return result
        }
    }
}

/**
 * A track's words and the offset the user has nudged them by. The offset is per track and is
 * applied here so the screen never has to think about it.
 */
data class Lyrics(
    val source: LyricsSource,
    val lines: List<LyricLine>,
    val offsetMs: Long = 0L,
    /** The sheet's own page, which the badge links to where a provider asks for credit. */
    val pageUrl: String? = null,
) {
    val wordSynced: Boolean get() = lines.any { it.wordSynced }
    val isEmpty: Boolean get() = lines.isEmpty()

    private fun at(positionMs: Long): Long = positionMs - offsetMs

    /** The index of the line being sung, or -1 before the first line. */
    fun lineAt(positionMs: Long): Int {
        val time = at(positionMs)
        var found = -1
        lines.forEachIndexed { index, line ->
            if (line.startMs <= time) found = index else return@forEachIndexed
        }
        return found
    }

    /** The word being sung inside [line], or -1 when that line has no word timings. */
    fun wordAt(positionMs: Long, line: Int): Int {
        val words = lines.getOrNull(line)?.words ?: return -1
        val time = at(positionMs)
        var found = -1
        words.forEachIndexed { index, word ->
            if (word.startMs <= time) found = index else return@forEachIndexed
        }
        return found
    }

    /** How much of [word] has been sung, 0 to 1, for the highlight sweep. */
    fun wordProgress(positionMs: Long, line: Int, word: Int): Float {
        val entry = lines.getOrNull(line)?.words?.getOrNull(word) ?: return 0f
        val span = (entry.endMs - entry.startMs).coerceAtLeast(1L)
        return ((at(positionMs) - entry.startMs).toFloat() / span).coerceIn(0f, 1f)
    }

    fun withOffset(offset: Long): Lyrics = copy(offsetMs = offset)
}
