package com.eyadmkv.nagham.ui

import com.eyadmkv.nagham.data.model.Library

private const val AR = "٠١٢٣٤٥٦٧٨٩"

/** Arabic-Indic digits everywhere in the Arabic UI (COPY.md rule 1). */
fun arabicDigits(input: String): String = buildString {
    for (ch in input) {
        val i = ch - '0'
        append(if (i in 0..9) AR[i] else ch)
    }
}

/**
 * The app's Arabic-Indic digit setting, as the player sees it.
 *
 * The copied player formats numbers deep inside composables that take no parameters from the
 * app, so the setting reaches them here: PlayerScreen provides it once for the whole screen and
 * the shared string formatter reads it. The scrubber takes it as a parameter instead, because
 * that call site is the app's own.
 */
val LocalArabicDigits = androidx.compose.runtime.compositionLocalOf { true }

/** `٫` for the decimal and `٬` for thousands (COPY.md rule 8). */
fun arabicSeparators(input: String): String =
    input.replace('.', '٫').replace(',', '٬')

/**
 * A number that arrived inside a string someone else wrote, drawn in this app's digits.
 *
 * YouTube states an artist's counts and a release's year inside its own sentence ("7.56 مليون",
 * "ألبوم · 2024") and sends Latin digits for them even when the request asked for Arabic.
 * COPY.md rule 1 puts Arabic-Indic digits everywhere in this interface, and rule 8 wants `٫` for
 * the decimal, so the digits are converted where the string is drawn. The words stay YouTube's;
 * only the numerals change, and the setting turns them back to Latin as it does for every other
 * number in the app.
 */
fun providerDigits(input: String, arabic: Boolean = true): String =
    if (arabic) arabicDigits(arabicSeparators(input)) else input

/**
 * Times are `م:ثث` with the seconds zero-padded, and hours appear only past 60 minutes
 * (COPY.md rule 2).
 */
fun formatDuration(ms: Long, arabic: Boolean = true): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    val text = if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    return if (arabic) arabicDigits(text) else text
}

/** The remaining time, with the leading minus the mockups use (COPY.md rule 3). */
fun formatRemaining(ms: Long, arabic: Boolean = true): String =
    "-" + formatDuration(ms, arabic)

/**
 * Times read left to right. A number with a colon in it is one run and the bidi algorithm already
 * keeps it in order inside an Arabic paragraph, so a bare duration needs nothing; what does need
 * it is a time carrying a sign, because the minus is a neutral that takes the paragraph's own
 * direction and lands after the digits ("2:32-"). The scrubber's remaining time is drawn with this.
 */
val TimeDirection = androidx.compose.ui.text.style.TextDirection.Ltr

/**
 * [this] style laid out left to right, for a Text that draws nothing but a time. Compose's Text
 * takes no textDirection argument, so the direction rides on the style.
 */
fun androidx.compose.ui.text.TextStyle.ltr(): androidx.compose.ui.text.TextStyle =
    copy(textDirection = TimeDirection)

fun formatCount(n: Int, arabic: Boolean = true): String =
    if (arabic) arabicDigits(n.toString()) else n.toString()

fun formatCount(n: Long, arabic: Boolean = true): String =
    if (arabic) arabicDigits(n.toString()) else n.toString()

/** Counted phrases rather than a glued noun (COPY.md rule 7). English uses the plain one/other rule. */
fun songs(count: Int, arabic: Boolean = true): String {
    val n = formatCount(count, arabic)
    if (Localized.isEnglish) return if (count == 1) "$n song" else "$n songs"
    return when (count) {
        1 -> "$n أغنية"
        2 -> "$n أغنيتان"
        in 3..10 -> "$n أغانٍ"
        else -> "$n أغنية"
    }
}

fun albums(count: Int, arabic: Boolean = true): String {
    val n = formatCount(count, arabic)
    if (Localized.isEnglish) return if (count == 1) "$n album" else "$n albums"
    return when (count) {
        1 -> "$n ألبوم"
        2 -> "$n ألبومان"
        in 3..10 -> "$n ألبومات"
        else -> "$n ألبومًا"
    }
}

fun folders(count: Int, arabic: Boolean = true): String {
    val n = formatCount(count, arabic)
    if (Localized.isEnglish) return if (count == 1) "$n folder" else "$n folders"
    return when (count) {
        1 -> "$n مجلد"
        2 -> "$n مجلدان"
        in 3..10 -> "$n مجلدات"
        else -> "$n مجلدًا"
    }
}

fun results(count: Int, arabic: Boolean = true): String {
    val n = formatCount(count, arabic)
    if (Localized.isEnglish) return if (count == 1) "$n result" else "$n results"
    return when {
        count in 3..10 -> "$n نتائج"
        else -> "$n نتيجة"
    }
}

fun formatBytes(bytes: Long, arabic: Boolean = true): String {
    val gb = bytes / 1_073_741_824.0
    val mb = bytes / 1_048_576.0
    val en = Localized.isEnglish
    val text = if (gb >= 1.0) "%.1f %s".format(java.util.Locale.ROOT, gb, if (en) "GB" else "جيجابايت") else "%.0f %s".format(java.util.Locale.ROOT, mb, if (en) "MB" else "ميجابايت")
    return if (arabic) arabicDigits(arabicSeparators(text)) else text
}

/** `٢٤٧ أغنية · ١٨ ألبومًا · ٢٫٤ جيجابايت` under the Home title. */
fun formatSummary(library: Library, arabic: Boolean = true): String {
    val parts = mutableListOf<String>()
    if (library.trackCount > 0) parts += songs(library.trackCount, arabic)
    if (library.albums.isNotEmpty()) parts += albums(library.albums.size, arabic)
    if (library.totalBytes > 0) parts += formatBytes(library.totalBytes, arabic)
    return parts.joinToString(" · ")
}

/** `١١:٠٤ مساءً` for the last scan line in Folders (COPY.md). */
fun formatClock(hourOfDay: Int, minute: Int, arabic: Boolean = true): String {
    val h12 = when {
        hourOfDay % 12 == 0 -> 12
        else -> hourOfDay % 12
    }
    val suffix = if (hourOfDay < 12) S.s183 else S.s230
    val text = "%d:%02d %s".format(h12, minute, suffix)
    return if (arabic) arabicDigits(text) else text
}

/** `٤٦ دقيقة` under an hour, `١٠ ساعات` above it, for album and artist meta lines. */
fun formatSpan(ms: Long, arabic: Boolean = true): String {
    val minutes = (ms / 60_000).coerceAtLeast(0)
    if (Localized.isEnglish) {
        val h = minutes / 60
        val m = minutes % 60
        return when {
            h > 0 && m > 0 -> "${formatCount(h, arabic)} hr ${formatCount(m, arabic)} min"
            h > 0 -> "${formatCount(h, arabic)} hr"
            else -> "${formatCount(minutes, arabic)} min"
        }
    }
    return when {
        minutes >= 60 -> {
            val hours = minutes / 60
            val rest = minutes % 60
            val n = formatCount(hours, arabic)
            val base = if (hours in 3L..10L) "$n ساعات" else "$n ساعة"
            if (rest == 0L) base else "$base و${formatCount(rest, arabic)} دقيقة"
        }
        minutes == 1L -> S.s175
        minutes == 2L -> S.s176
        minutes in 3L..10L -> "${formatCount(minutes, arabic)} دقائق"
        else -> "${formatCount(minutes, arabic)} دقيقة"
    }
}
