/*
 * Written for Nagham on 2026-12-10, as part of the BitChord player port
 * (github.com/kushagrasinghx/BitChord, commit 06b6585, GPL-3.0).
 * The lifted player draws a Song; this is what turns Nagham's PlayerUiState into one.
 */
package com.eyadmkv.nagham.ui.player

import androidx.compose.runtime.Immutable
import com.eyadmkv.nagham.data.player.PLAYER_ART_PX
import com.eyadmkv.nagham.data.player.Song
import com.eyadmkv.nagham.data.player.artworkAt
import com.eyadmkv.nagham.playback.PlayerUiState

/**
 * Everything the lifted player draws, in the shape it expects.
 *
 * The lifted screens were written against BitChord's `Song` and `PlaybackPosition`. Nagham's
 * playback lives in [PlayerUiState], published by the media session, and its queue lives in
 * [com.eyadmkv.nagham.playback.QueueStore]. This is the one place the two meet.
 *
 * What the bridge deliberately does not do:
 *
 *  - It does not reorder, re-shuffle or rebuild the queue. `QueueStore` stays the only thing that
 *    decides queue order, so un-shuffling still restores album order and a queue still survives
 *    process death (f843cef). The player only ever shows what the session reports.
 *  - It does not touch the sleep timer. [sleepTimerEndsAtMs] is the same instant the timer screen
 *    set, carried so the player can show it.
 *  - It does not decide what a stream failure says. [failureText] is Nagham's own message for
 *    [PlayerUiState.failure], passed through unchanged; the player shows it in the row the lifted
 *    design keeps for it.
 */
@Immutable
data class PlayerScreenState(
    /** The track the player is on, as the player's own model. Never null once a track is loaded. */
    val song: Song? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    /**
     * When [positionMs] was true, on the same clock [PlaybackPosition.report] takes. The session
     * samples the playhead on its own tick, so a consumer that stamps the sample on arrival is
     * behind it by however long the state took to travel.
     */
    val sampledAtNanos: Long = 0L,
    val durationMs: Long = 0L,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    val shuffle: Boolean = false,
    /** Nagham's repeat mode: 0 off, 1 all, 2 one. */
    val repeat: Int = 0,
    /** The item came from YouTube Music rather than from a file on the phone. */
    val isStream: Boolean = false,
    /** Nagham's own text for why the current item will not play, while it will not play. */
    val failureText: String? = null,
    /** When the sleep timer fires, in `System.currentTimeMillis()`, or null when none is set. */
    val sleepTimerEndsAtMs: Long? = null,
    /** The session's queue in play order, as the player's rows. */
    val queue: List<Song> = emptyList(),
    /** Where the playing entry sits in [queue]. */
    val queueIndex: Int = 0,
) {
    val title: String get() = song?.title.orEmpty()
    val artist: String get() = song?.artist.orEmpty()
    val album: String? get() = song?.albumName

    /** The cover, asked for at the size the player actually draws it. */
    val artUri: String? get() = song?.artworkAt(PLAYER_ART_PX)

    val progress: Float
        get() = if (durationMs <= 0L) 0f else (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)

    val repeatOne: Boolean get() = repeat == 2
}

/**
 * Nagham's playback state, as the player's.
 *
 * [song] is the queue's own entry for what is playing, when the caller has it; without one the
 * display fields still come through, which is what keeps the player drawn during the moment after
 * a restore and before the queue has been read back.
 */
fun playerScreenState(
    player: PlayerUiState,
    song: Song? = null,
    failureText: String? = null,
    sleepTimerEndsAtMs: Long? = null,
): PlayerScreenState {
    val track = song ?: Song(
        videoId = "",
        title = player.title,
        artist = player.artist,
        // Without this the album was null on every item the queue had not been read back for,
        // which is exactly the moment after a restore the fallback exists for.
        albumName = player.album,
        albumId = player.albumId,
        artistId = player.artistId,
        thumbnailUrl = player.artUri,
    )
    return PlayerScreenState(
        song = track,
        isPlaying = player.isPlaying,
        positionMs = player.positionMs,
        sampledAtNanos = player.sampledAtNanos,
        durationMs = player.durationMs,
        hasNext = player.hasNext,
        hasPrevious = player.hasPrevious,
        shuffle = player.shuffle,
        repeat = player.repeat,
        isStream = player.isStream,
        failureText = failureText,
        sleepTimerEndsAtMs = sleepTimerEndsAtMs,
        queue = player.queue,
        queueIndex = player.queueIndex,
    )
}
