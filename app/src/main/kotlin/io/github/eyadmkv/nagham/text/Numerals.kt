package io.github.eyadmkv.nagham.text

/**
 * Digit shapes and durations.
 *
 * The Arabic locales set their numbers in Arabic-Indic digits, and every time
 * on screen comes from here, so the digits and the tabular alignment are decided
 * in one place instead of at each call site. A Latin-digit locale passes
 * `arabicIndic = false` and gets the same formatting in Western digits.
 */
object Numerals {

    private const val ARABIC_INDIC_ZERO = '\u0660'

    /** Rewrites the ASCII digits in [value] as Arabic-Indic ones, leaving the rest alone. */
    fun toArabicIndic(value: String): String = buildString(value.length) {
        for (character in value) {
            append(
                if (character in '0'..'9') {
                    ARABIC_INDIC_ZERO + (character - '0')
                } else {
                    character
                },
            )
        }
    }

    /** [value] in the digits of the locale, without grouping separators. */
    fun format(value: Int, arabicIndic: Boolean = true): String =
        if (arabicIndic) toArabicIndic(value.toString()) else value.toString()

    /**
     * `m:ss`, or `h:mm:ss` once the duration reaches an hour.
     *
     * Rounded to the nearest second, so a 5:26 track never shows 5:25 because of
     * the millisecond remainder, and clamped at zero rather than showing a
     * negative time if a position overshoots its duration.
     */
    fun formatDuration(milliseconds: Long, arabicIndic: Boolean = true): String {
        val totalSeconds = (milliseconds.coerceAtLeast(0L) + 500L) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        val text = if (hours > 0L) {
            "$hours:${minutes.twoDigits()}:${seconds.twoDigits()}"
        } else {
            "$minutes:${seconds.twoDigits()}"
        }
        return if (arabicIndic) toArabicIndic(text) else text
    }

    /**
     * Elapsed and remaining for the player's progress line.
     *
     * Returned as a pair rather than two independent calls so the two always add
     * up to the track length: the position is clamped into the duration first,
     * and the remainder is computed from the same clamped value.
     */
    fun splitElapsedRemaining(
        durationMilliseconds: Long,
        positionMilliseconds: Long,
        arabicIndic: Boolean = true,
    ): Pair<String, String> {
        val duration = durationMilliseconds.coerceAtLeast(0L)
        val position = positionMilliseconds.coerceIn(0L, duration)
        return formatDuration(position, arabicIndic) to
            formatDuration(duration - position, arabicIndic)
    }

    private fun Long.twoDigits(): String = if (this < 10L) "0$this" else toString()
}
