/*
 * Lifted from BitChord (github.com/kushagrasinghx/BitChord), commit 06b6585, GPL-3.0.
 * Modified for Nagham on 2026-12-10: kept as it is, moved into Nagham's package.
 * Nagham is GPL-3.0 as well, so this file stays under that licence and the corresponding
 * source ships with every build (docs/RELEASING.md).
 */
package com.eyadmkv.nagham.data.streaming

import java.text.Normalizer
import java.util.Locale

/**
 * A name as it is compared, not as it is drawn.
 *
 * Case, the marks a locale puts on its letters, and runs of space do not change who an artist is,
 * so "Beyoncé", "beyonce" and "BEYONCÉ" are one name here. Everything else is left alone: a
 * different spelling is a different artist, and pretending otherwise is how the wrong face ends up
 * behind a header.
 */
fun normalizedArtistName(raw: String): String =
    Normalizer.normalize(raw, Normalizer.Form.NFD)
        .replace(COMBINING_MARKS, "")
        .lowercase(Locale.ROOT)
        .replace(REPEATED_SPACE, " ")
        .trim()

/** The marks a locale puts on its letters, which do not change who wrote them. */
private val COMBINING_MARKS = Regex("\\p{InCombiningDiacriticalMarks}+")

private val REPEATED_SPACE = Regex("\\s+")
