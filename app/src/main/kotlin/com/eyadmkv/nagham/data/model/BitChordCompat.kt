/*
 * Written for Nagham on 2026-12-10, for the BitChord player port.
 *
 * BitChord's screens import their models from `data.model`. Nagham already has every one of those
 * types, but under `data.player` and `data.lyrics`, because that is where the seam put them. Rather
 * than edit the imports of a hundred copied files, this gives the copied code the names it was
 * written against. Nothing is duplicated: these are aliases, so a `Song` here *is* Nagham's
 * `Song`, and the queue, the adapter and the player all agree about the same object.
 */
package com.eyadmkv.nagham.data.model


typealias Song = com.eyadmkv.nagham.data.player.Song
typealias QueueTier = com.eyadmkv.nagham.data.player.QueueTier
typealias QueueEntryIdentity = com.eyadmkv.nagham.data.player.QueueEntryIdentity
typealias ArtistRef = com.eyadmkv.nagham.data.player.ArtistRef
typealias LikeStatus = com.eyadmkv.nagham.data.player.LikeStatus
typealias PlaybackSourceType = com.eyadmkv.nagham.data.player.PlaybackSourceType
typealias PlayerTheme = com.eyadmkv.nagham.data.player.PlayerTheme
typealias LastPlayerScreen = com.eyadmkv.nagham.data.player.LastPlayerScreen
typealias LyricLine = com.eyadmkv.nagham.data.lyrics.LyricLine
typealias LyricsSource = com.eyadmkv.nagham.data.lyrics.LyricsSource

/** The artwork sizes the copied screens ask for, at the names they were written against. */
val PLAYER_ART_PX: Int = com.eyadmkv.nagham.data.player.PLAYER_ART_PX
val ROW_ART_PX: Int = com.eyadmkv.nagham.data.player.ROW_ART_PX
val CARD_ART_PX: Int = com.eyadmkv.nagham.data.player.CARD_ART_PX
val PLAYER_ART_MEMORY_CACHE_KEY_EXTRA: String =
    com.eyadmkv.nagham.data.player.PLAYER_ART_MEMORY_CACHE_KEY_EXTRA

/**
 * Kotlin cannot alias an extension function, so these forward to Nagham's own. One implementation,
 * two names.
 */
fun Song.artworkAt(px: Int): String? = com.eyadmkv.nagham.data.player.artworkAt(this, px)

fun Song.durationMillis(): Long = com.eyadmkv.nagham.data.player.durationMillis(this)
