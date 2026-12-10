package com.eyadmkv.nagham.data

/** The locale tags BitChord's lyrics pane asks about, from the platform's own list. */
object LocaleTags {
    fun languageTag(tag: String): String = tag.substringBefore('-')
}
