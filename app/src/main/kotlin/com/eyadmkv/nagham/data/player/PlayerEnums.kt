/*
 * Lifted from BitChord (github.com/kushagrasinghx/BitChord), commit 06b6585, GPL-3.0.
 * Modified for Nagham on 2026-12-10: package changed; BitChord's AudioQuality is left behind because Nagham already has its own quality row, and the AutoMix enums are dropped with AutoMix itself. MixBlend survives as the interface the lifted scrubber reads.
 * Nagham is GPL-3.0 as well, so this file stays under that licence and the corresponding
 * source ships with every build (docs/RELEASING.md).
 */
package com.eyadmkv.nagham.data.player

/** What the phone's main player stands on, below the artwork. */
enum class PlayerTheme {
    /** The artwork's own colours hung off its bottom edge, as a mesh. */
    DEFAULT,

    /** Four quantised blobs, drifting behind the whole screen. */
    LEGACY,

    /** The cover blurred across the whole screen, as the lyrics and queue are. */
    SIMPLE,
}

/** The surface that was last open inside the expanded player. */
enum class LastPlayerScreen {
    MAIN,
    LYRICS,
    QUEUE,
}

/** A queue-level origin shown above Now Playing. */
enum class PlaybackSourceType {
    HOME,
    SEARCH,
    HISTORY,
    REPLAY,
    EXPLORE,
    BROWSE,
    SHARED_LINK,
    QUEUE,
}

/**
 * Whether the listener liked or disliked the track, or left it alone.
 *
 * Nagham has no account, so this is local only: it is what the heart on the player shows, and it
 * never leaves the device.
 */
enum class LikeStatus { LIKE, DISLIKE, INDIFFERENT }

/**
 * The beat grid an AutoMix blend publishes, which the scrubber's pulse locks to.
 *
 * AutoMix is not in Nagham: it needs an on-device beat and downbeat model Nagham does not ship, so
 * nothing supplies a blend and the pulse in ThinSlider stays inert. The type exists because the
 * lifted scrubber reads it, and it is the seam AutoMix would implement if it lands.
 */
interface MixBlend {
    /** Whether the blend is playing; a paused blend lets the pulse settle and the clock stop. */
    val playing: Boolean

    /** One beat in milliseconds, or 0 when the tempo is unknown. */
    val beatMs: Float

    /** The `System.nanoTime` reading the beat grid is anchored to. */
    val beatAnchorNanos: Long
}
