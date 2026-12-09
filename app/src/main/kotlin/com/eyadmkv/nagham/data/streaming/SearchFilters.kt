package com.eyadmkv.nagham.data.streaming

/**
 * YouTube Music's own search categories, as the tokens its own client sends.
 *
 * These are copied verbatim from the reference implementation's filter set (BitChord,
 * GPL-3.0, `SearchFilter` in its `data/model/Models.kt`) rather than reverse-engineered:
 * a wrong token does not error, it quietly returns the unfiltered page, which would look
 * like a filter that does nothing. `ALL` is the mixed page and carries no token.
 *
 * The labels live in the UI, not here: this file knows what to ask YouTube for, and the
 * screen knows what to call it in Arabic.
 */
enum class SearchFilter(val params: String?) {
    ALL(null),
    SONGS("EgWKAQIIAWoKEAkQChAFEAMQBA=="),
    VIDEOS("EgWKAQIQAWoKEAkQChAFEAMQBA=="),
    ALBUMS("EgWKAQIYAWoKEAkQChAFEAMQBA=="),
    ARTISTS("EgWKAQIgAWoKEAkQChAFEAMQBA=="),
}
