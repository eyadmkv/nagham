package com.eyadmkv.nagham.data

/** The locale tags BitChord's lyrics pane asks about, from the platform's own list. */
object LocaleTags {
    fun languageTag(tag: String): String = tag.substringBefore('-')

    /**
     * What the lyrics endpoint wants as `tl`. Google reads zh-TW / zh-CN as scripts; a bare "zh"
     * always comes back Simplified and "zh-Hant" is not reliably honoured, so script is mapped to
     * region before it is sent. Taken from BitChord's LocaleTags.
     */
    fun translationWireTarget(tag: String): String {
        val t = tag.trim().replace('_', '-')
        val lower = t.lowercase()
        return when {
            lower == "zh-tw" || lower == "zh-hant" -> "zh-TW"
            lower == "zh-cn" || lower == "zh-hans" -> "zh-CN"
            else -> t.ifBlank { "en" }
        }
    }

    /** Whether a tag names Chinese at all, which the lyrics pane treats differently. */
    fun isChineseTag(tag: String): Boolean =
        tag.trim().replace('_', '-').lowercase().startsWith("zh")
}
