package com.eyadmkv.nagham.ui

private const val AR = "٠١٢٣٤٥٦٧٨٩"

/** Arabic-Indic digits everywhere in the Arabic UI (DESIGN.md §4). */
fun arabicDigits(input: String): String = buildString {
    for (ch in input) {
        val i = ch - '0'
        append(if (i in 0..9) AR[i] else ch)
    }
}

fun formatDuration(ms: Long, arabic: Boolean = true): String {
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    val text = if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
    return if (arabic) arabicDigits(text) else text
}

fun formatCount(n: Int, arabic: Boolean = true): String =
    if (arabic) arabicDigits(n.toString()) else n.toString()

fun formatBytes(bytes: Long, arabic: Boolean = true): String {
    val gb = bytes / 1_073_741_824.0
    val mb = bytes / 1_048_576.0
    val text = if (gb >= 1.0) "%.1f GB".format(gb) else "%.0f MB".format(mb)
    return if (arabic) arabicDigits(text) else text
}
