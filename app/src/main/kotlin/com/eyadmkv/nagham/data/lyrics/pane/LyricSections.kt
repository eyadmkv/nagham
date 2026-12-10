package com.eyadmkv.nagham.data.lyrics.pane

/**
 * Whether a plain lyric line is one of Genius's section markers — `[Chorus]`,
 * `[Verse 2: Artist]` — rather than words to sing.
 */
fun isGeniusSectionHeader(text: String): Boolean {
    val trimmed = text.trim()
    if (!trimmed.startsWith("[") || !trimmed.endsWith("]") || trimmed.length !in 3..60) return false
    // The brackets alone are not the marker. A plain lyric can be bracketed - "[I love you]" is a
    // line to sing - and treating every bracketed line as a header dropped those lines out of the
    // song entirely. Only a name Genius would use for a section counts, with the optional number
    // and " : Artist" that follows it.
    return SECTION_NAME.matches(trimmed.substring(1, trimmed.length - 1).trim())
}

private val SECTION_NAME = Regex(
    "(?i)(intro|outro|verse|chorus|pre[- ]?chorus|post[- ]?chorus|bridge|hook|refrain|" +
        "instrumental|interlude|solo|breakdown|break|spoken|skit|ad-?libs?)" +
        "(\\s*\\d+)?(\\s*[:\\-].*)?",
)
