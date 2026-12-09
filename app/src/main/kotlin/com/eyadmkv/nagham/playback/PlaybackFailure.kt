package com.eyadmkv.nagham.playback

import com.eyadmkv.nagham.data.streaming.StreamFailure

/**
 * Why the track on the player failed to load, for the screen to say out loud.
 *
 * The player is in the service and the screen is in the activity, and Media3 carries no room for
 * our own exception, so the service parks it here and [PlaybackConnection] reads it into
 * [PlayerUiState]. One process, one player: a plain field with a volatile write is enough, and it
 * is cleared as soon as a track plays so a stale reason never outlives its failure.
 */
object PlaybackFailure {

    @Volatile
    var current: StreamFailure? = null
        private set

    fun set(failure: StreamFailure) {
        current = failure
    }

    fun clear() {
        current = null
    }
}
