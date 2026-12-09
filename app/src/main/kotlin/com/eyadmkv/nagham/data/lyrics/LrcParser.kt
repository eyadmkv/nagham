package com.eyadmkv.nagham.data.lyrics

/**
 * LRC, plain and enhanced. Plain lines carry one timestamp; enhanced lines carry a timestamp per
 * word inside `<...>` (the A2 extension), which is what makes a track word-synced without a
 * provider. TTML is not parsed here yet.
 */
object LrcParser {

    private val lineStamp = Regex("""\[(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?]""")
    private val wordStamp = Regex("""<(\d{1,3}):(\d{1,2})(?:[.:](\d{1,3}))?>""")
    private val offsetTag = Regex("""\[offset:\s*([+-]?\d+)]""", RegexOption.IGNORE_CASE)

    /** The `[offset:]` tag in milliseconds, or 0. */
    fun offset(text: String): Long =
        offsetTag.find(text)?.groupValues?.get(1)?.toLongOrNull() ?: 0L

    fun parse(text: String, source: LyricsSource = LyricsSource.Sidecar): Lyrics {
        val entries = mutableListOf<Pair<Long, String>>()
        text.lineSequence().forEach { raw ->
            val line = raw.trim()
            if (line.isEmpty()) return@forEach
            val stamps = lineStamp.findAll(line).toList()
            if (stamps.isEmpty()) return@forEach
            val body = line.substring(stamps.last().range.last + 1).trim()
            if (body.isEmpty()) return@forEach
            stamps.forEach { stamp -> entries += millis(stamp.groupValues) to body }
        }
        val ordered = entries.sortedBy { it.first }
        val lines = ordered.mapIndexed { index, (start, body) ->
            val end = ordered.getOrNull(index + 1)?.first ?: (start + estimate(body))
            LyricLine(startMs = start, endMs = end, text = stripWords(body), words = words(body))
        }
        return Lyrics(source = source, lines = lines, offsetMs = offset(text))
    }

    private fun millis(groups: List<String>): Long {
        val minutes = groups[1].toLongOrNull() ?: 0L
        val seconds = groups[2].toLongOrNull() ?: 0L
        val fraction = groups.getOrNull(3)?.takeIf { it.isNotEmpty() }?.let { part ->
            val padded = part.padEnd(3, '0').take(3)
            padded.toLongOrNull() ?: 0L
        } ?: 0L
        return minutes * 60_000 + seconds * 1_000 + fraction
    }

    /** The words with their stamps, when the line has them. */
    private fun words(body: String): List<LyricWord> {
        val stamps = wordStamp.findAll(body).toList()
        if (stamps.size < 2) return emptyList()
        val result = mutableListOf<LyricWord>()
        stamps.forEachIndexed { index, stamp ->
            val start = millis(listOf("", stamp.groupValues[1], stamp.groupValues[2], stamp.groupValues.getOrElse(3) { "" }))
            val textStart = stamp.range.last + 1
            val textEnd = stamps.getOrNull(index + 1)?.range?.first ?: body.length
            val word = body.substring(textStart, textEnd).trim()
            if (word.isEmpty()) return@forEachIndexed
            val end = stamps.getOrNull(index + 1)?.let {
                millis(listOf("", it.groupValues[1], it.groupValues[2], it.groupValues.getOrElse(3) { "" }))
            } ?: (start + 320L)
            result += LyricWord(word, start, end)
        }
        return result
    }

    /** The line without its word stamps, which is what a line-synced render draws. */
    private fun stripWords(body: String): String = body.replace(wordStamp, "").trim()

    /** A rough length for the last line, so it has somewhere to end. */
    private fun estimate(text: String): Long = (text.length * 55L).coerceIn(1_200L, 6_000L)
}
