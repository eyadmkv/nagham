package com.eyadmkv.nagham.data.lyrics

/**
 * TTML, the timed-text format Apple and others ship beside a track. Only what a lyrics file
 * uses: `<p begin end>` lines with optional `<span begin end>` words. Anything else in the
 * document is ignored rather than guessed at.
 */
object TtmlParser {

    private val paragraph = Regex("""<p\b([^>]*)>(.*?)</p>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val span = Regex("""<span\b([^>]*)>(.*?)</span>""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val begin = Regex("""\bbegin\s*=\s*"([^"]+)"""", RegexOption.IGNORE_CASE)
    private val end = Regex("""\bend\s*=\s*"([^"]+)"""", RegexOption.IGNORE_CASE)

    fun parse(text: String, source: LyricsSource = LyricsSource.Sidecar): Lyrics? {
        val lines = mutableListOf<LyricLine>()
        paragraph.findAll(text).forEach { match ->
            val attributes = match.groupValues[1]
            val body = match.groupValues[2]
            val start = time(attributes, begin) ?: return@forEach
            val finish = time(attributes, end) ?: (start + 2_000)
            val words = mutableListOf<LyricWord>()
            // Where each span sits in the stripped line: what the body held before it, stripped the
            // same way, is what precedes it. A line can say the same word twice — once untimed and
            // once inside a span — and without this the pane would sweep the wrong copy.
            var rawCursor = 0
            var plainCursor = 0
            span.findAll(body).forEach { word ->
                val wordStart = time(word.groupValues[1], begin) ?: return@forEach
                val wordEnd = time(word.groupValues[1], end) ?: (wordStart + 320)
                val clean = strip(word.groupValues[2])
                if (clean.isNotEmpty()) {
                    val before = strip(body.substring(rawCursor, word.range.first))
                    words += LyricWord(clean, wordStart, wordEnd, startChar = plainCursor + before.length)
                    plainCursor += before.length + clean.length
                    rawCursor = word.range.last + 1
                }
            }
            val plain = strip(body)
            if (plain.isEmpty()) return@forEach
            lines += LyricLine(startMs = start, endMs = finish, text = plain, words = words)
        }
        if (lines.isEmpty()) return null
        return Lyrics(source = source, lines = lines.sortedBy { it.startMs })
    }

    private fun time(attributes: String, pattern: Regex): Long? {
        val value = pattern.find(attributes)?.groupValues?.get(1) ?: return null
        return clock(value)
    }

    /** `00:01:02.345`, `00:01:02:345` or `1:02.345`. */
    private fun clock(value: String): Long? {
        val parts = value.trim().replace(',', '.').split(':')
        if (parts.size < 2) return null
        val hours = if (parts.size >= 3) parts[0].toLongOrNull() ?: 0L else 0L
        val minutes = parts[parts.size - 2].toLongOrNull() ?: return null
        val seconds = parts.last().toDoubleOrNull() ?: return null
        return hours * 3_600_000 + minutes * 60_000 + (seconds * 1_000).toLong()
    }

    private fun strip(html: String): String =
        html.replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(Regex("\\s+"), " ")
            .trim()
}
