/*
 * Adapted from BitChord (github.com/kushagrasinghx/BitChord), commit 06b6585, GPL-3.0.
 * Modified for Nagham on 2026-12-10: package and imports rewritten, and its data calls wired
 * to Nagham's own. Nagham is GPL-3.0 as well, so this file stays under that licence and the
 * corresponding source ships with every build (docs/RELEASING.md).
 */
package com.eyadmkv.nagham.data.sources

/**
 * The shape of a source-backed track's id — `src:<configId>::<trackId>` — as the
 * queue carries it. Parsed here, where the stream stats can read it too; the
 * phone's SourceRegistry mints them.
 */
object SourceTrackKeys {
    const val PREFIX = "src:"
    const val SEPARATOR = "::"

    /** The `(configId, trackId)` inside a key, or null if this is an ordinary YouTube id. */
    fun parse(key: String): Pair<String, String>? {
        if (!key.startsWith(PREFIX)) return null
        val body = key.removePrefix(PREFIX)
        val cut = body.indexOf(SEPARATOR)
        if (cut <= 0) return null
        return body.substring(0, cut) to body.substring(cut + SEPARATOR.length)
    }
}
