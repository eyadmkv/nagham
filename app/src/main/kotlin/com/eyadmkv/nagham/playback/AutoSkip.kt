package com.eyadmkv.nagham.playback

import com.eyadmkv.nagham.data.streaming.StreamFailure

/**
 * What to do after a track fails to play.
 *
 * Adapted from Metrolist's `shared/src/commonMain/kotlin/.../playback/PlaybackRecoveryPolicy.kt`
 * (Metrolist Project (C) 2026, GPL-3.0), modified for Nagham: their policy also drives a retry
 * ladder and a service restart, this one only answers the question the player asks - advance or
 * stop - and leaves the ladder to [com.eyadmkv.nagham.data.streaming.StreamResolver].
 *
 * The rule that matters is that skipping is a kindness and stopping is the truth. A track that is
 * gone, restricted or has no playable audio will not play on a second attempt, so moving to the
 * next one keeps the music going. A track that failed because the phone is offline will play later,
 * so skipping would walk the person through their whole queue and leave them at the end of it with
 * nothing playing and no idea why. Repeat-one is a request to play this one thing, so it stops.
 * And it gives up after [maxInARow] skips in a row, because a queue where everything fails should
 * look like a failure, not like a playlist that keeps scrolling.
 */
class AutoSkip(
    private val maxInARow: Int = 3,
    private val rearmAfterMs: Long = 30_000L,
) {

    enum class Decision { Skip, Stop }

    private var inARow = 0
    private var progressSinceFailureMs = 0L
    private var lastPositionMs = 0L

    /** For tests and for the failure text: how many tracks were skipped without a recovery. */
    val skippedInARow: Int get() = inARow

    /**
     * @param failure why the track failed
     * @param repeatOne the player is in repeat-one
     * @param playIntent the person asked for playback (not paused, not stopped by a timer)
     * @param hasNext another item is queued after this one
     */
    fun onFailure(
        failure: StreamFailure,
        repeatOne: Boolean,
        playIntent: Boolean,
        hasNext: Boolean,
    ): Decision {
        val transient = failure is StreamFailure.Offline
        val skip = playIntent && hasNext && !repeatOne && !transient && inARow < maxInARow
        if (skip) {
            inARow++
            progressSinceFailureMs = 0L
            return Decision.Skip
        }
        return Decision.Stop
    }

    /**
     * Real playback progress rearms the budget: three failures spread over an hour of listening is
     * not the same thing as three in a row, and the person is not stuck in a loop.
     */
    fun onPosition(positionMs: Long, playing: Boolean) {
        val delta = positionMs - lastPositionMs
        lastPositionMs = positionMs
        if (!playing || delta <= 0L) return
        progressSinceFailureMs += delta
        if (progressSinceFailureMs >= rearmAfterMs) inARow = 0
    }

    /** A new item, a seek, or a deliberate play from the person clears the budget. */
    fun onUserAction() {
        inARow = 0
        progressSinceFailureMs = 0L
        lastPositionMs = 0L
    }
}
