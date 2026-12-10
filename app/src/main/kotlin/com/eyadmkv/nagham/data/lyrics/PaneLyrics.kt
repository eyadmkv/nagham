/*
 * Written for Nagham on 2026-12-10, as part of the BitChord player port
 * (github.com/kushagrasinghx/BitChord, commit 06b6585, GPL-3.0).
 *
 * The pane draws BitChord's lyric model; Nagham's own parser produces a different one. This maps
 * one onto the other, and it is the only place the two meet. Nagham's parsers, its repository and
 * its Lyrics type stay exactly as they were — the data the pane draws is what Nagham parsed.
 *
 * What the mapping decides:
 *  - Growth: a word keeps its own start and end, so the sweep interpolates between the timings
 *    Nagham's source actually gave. No syllable split is invented; a word fills evenly across its
 *    own span, which is the interpolation those timings describe.
 *  - Alignment: Start everywhere. Nagham's sources do not carry a line alignment.
 *  - Gaps: a stretch of silence of 1,500ms or more between two lines becomes a blank row, which is
 *    what the pane draws as the breathing space between verses. LRC marks some of these with a bare
 *    timestamp; both arrive here as silence and both become the same row.
 *  - Translation: the sub-line is null. Nagham has no second lyric track to put under the first.
 */
package com.eyadmkv.nagham.data.lyrics

import com.eyadmkv.nagham.data.lyrics.pane.LyricAlignment
import com.eyadmkv.nagham.data.lyrics.pane.LyricLine as PaneLine
import com.eyadmkv.nagham.data.lyrics.pane.LyricWord as PaneWord

/** Silence at or above this becomes its own blank row in the pane. */
private const val GAP_ROW_MS = 1_500L

/** These lyrics, in the shape the ported pane draws. */
fun Lyrics.asPaneLines(): List<PaneLine> {
    if (lines.isEmpty()) return emptyList()
    val out = ArrayList<PaneLine>(lines.size + 4)
    var previousEnd = 0L
    var first = true
    // The user's own nudge for this track. Nagham applies it when it answers "which line is
    // being sung", so the pane is handed the shifted times rather than the raw stamps.
    val shift = offsetMs
    for (line in lines) {
        // A blank line already in the source is a gap the parser chose to keep; it is not
        // duplicated, and it still counts as the silence before the next line.
        val start = line.startMs + shift
        val end = line.endMs + shift
        if (!first && start - previousEnd >= GAP_ROW_MS) {
            out += PaneLine(timeMs = previousEnd, text = "")
        }
        first = false
        out += PaneLine(
            timeMs = start,
            text = line.text,
            words = line.words.map { word ->
                PaneWord(
                    startMs = word.startMs + shift,
                    endMs = word.endMs + shift,
                    text = word.text,
                    startChar = word.startChar,
                )
            },
            sungUntilMs = end.takeIf { it > start },
            // No translation track on Nagham, so no sub-line under the original.
            background = null,
            alignment = LyricAlignment.Start,
            timingSource = null,
        )
        previousEnd = maxOf(previousEnd, end)
    }
    return out
}
