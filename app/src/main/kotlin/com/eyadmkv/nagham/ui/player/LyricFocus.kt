/*
 * Adapted from BitChord (github.com/kushagrasinghx/BitChord), commit 06b6585, GPL-3.0.
 * Modified for Nagham on 2026-12-10: package and imports rewritten, and its data calls wired
 * to Nagham's own. Nagham is GPL-3.0 as well, so this file stays under that licence and the
 * corresponding source ships with every build (docs/RELEASING.md).
 */
package com.eyadmkv.nagham.ui.player

import com.eyadmkv.nagham.data.lyrics.pane.LyricLine

/** Keep every unfinished vocal visible, including overlaps spanning more than two rows. */
internal fun activeLyricRows(lines: List<LyricLine>, positionMs: Long): List<Int> {
    val latest = lines.indexOfLast { it.timeMs <= positionMs }
    if (latest < 0) return emptyList()
    return (0..latest).filter { index ->
        val line = lines[index]
        index == latest || (!line.isGap &&
            (line.hasKnownEnd || line.background?.hasKnownEnd == true) &&
            line.timeMs <= positionMs && positionMs < line.endMs)
    }
}
