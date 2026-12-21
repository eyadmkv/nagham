package com.eyadmkv.nagham.ui.components

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch

/**
 * Where the container transform starts: the bounds, in root coordinates, of the artwork the user
 * tapped. The capsule and the album header set it just before they open the player, and the
 * player consumes it once, so a screen opened any other way just fades in
 * (docs/DESIGN.md §motion, mini player to Now Playing).
 */
object ContainerOrigin {
    /** Which surface the player was opened from: the capsule morphs, an album sleeve slides (§9.2). */
    enum class Kind { Capsule, Sleeve }

    var rect: Rect? = null
    var kind: Kind = Kind.Capsule

    /**
     * How far the finger had already dragged the capsule up, 0..1. The player starts its expansion
     * there instead of restarting from nothing (DESIGN.md §9.2, "the position is carried").
     */
    var startProgress: Float = 0f

    fun take(): Rect? = rect.also { rect = null }

    fun takeStartProgress(): Float = startProgress.also { startProgress = 0f }
}

/**
 * Play / pause: the glyph scales 0.9 -> 1.0 over 150ms when [key] changes; the button itself does
 * not cross-fade (docs/DESIGN.md §9.2). Reduce motion: no scale.
 */
@androidx.compose.runtime.Composable
fun androidx.compose.ui.Modifier.glyphPop(key: Any): androidx.compose.ui.Modifier {
    val reduce = com.eyadmkv.nagham.ui.theme.LocalReduceMotion.current
    val scale = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(1f) }
    androidx.compose.runtime.LaunchedEffect(key) {
        if (!reduce) {
            scale.snapTo(0.9f)
            scale.animateTo(1f, androidx.compose.animation.core.tween(150))
        }
    }
    return this.graphicsLayer { scaleX = scale.value; scaleY = scale.value }
}

/**
 * The iOS-style rubber band (DESIGN.md §9.3): pulling down at the top of a list moves the content
 * with 0.3 of the finger's travel and springs back over 300ms at damping 0.9, instead of Android's
 * stretch or glow. One of these sits in the scaffold, so every list in the app gets it.
 *
 * Two things this deliberately does not do:
 *
 *  - It does not follow the finger with a coroutine per event. `snapTo` inside `launch` meant the
 *    value read by the next event was the last one that had run, not the last one requested, so a
 *    fast drag coalesced events, lost travel and jumped. The follow is a plain float write now.
 *  - It does not consume the leftover at the bottom of a list. Nothing is drawn there, so
 *    swallowing it made the end of a long list feel dead, and it hid the leftover from the
 *    connections further out (the nav pill restores itself on that pull).
 */
class RubberBandState(private val density: Float) {

    /** How far the content is pulled, in pixels. Positive is down. */
    val offset = androidx.compose.runtime.mutableFloatStateOf(0f)

    private val limit = 96f * density

    val connection =
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
            ): androidx.compose.ui.geometry.Offset {
                // Downward only: a list can be pulled away from its top edge, and that is the pull
                // the design describes. Upward leftover is left for whoever else wants it.
                if (available.y <= 0f) return androidx.compose.ui.geometry.Offset.Zero
                val next = (offset.value + available.y * RESISTANCE).coerceIn(0f, limit)
                if (next == offset.value) return androidx.compose.ui.geometry.Offset.Zero
                offset.value = next
                // Consume it so the platform does not also stretch the list.
                return androidx.compose.ui.geometry.Offset(0f, available.y)
            }

            override suspend fun onPostFling(
                consumed: androidx.compose.ui.unit.Velocity,
                available: androidx.compose.ui.unit.Velocity,
            ): androidx.compose.ui.unit.Velocity {
                if (offset.value != 0f) {
                    // Spring back from the pull that is already there. The endpoints were the other
                    // way round, so a 60px pull animated out to 18 and then snapped to zero
                    // instead of coming back, and the band read as stretching as the finger left.
                    val pulled = offset.value
                    androidx.compose.animation.core.animate(
                        initialValue = pulled,
                        targetValue = 0f,
                        animationSpec = androidx.compose.animation.core.spring(
                            dampingRatio = 0.9f,
                            stiffness = 400f,
                        ),
                    ) { value, _ -> offset.value = value }
                    offset.value = 0f
                }
                return androidx.compose.ui.unit.Velocity.Zero
            }
        }

    companion object {
        /** Resistance 0.3: the content moves a third of the finger. */
        const val RESISTANCE = 0.3f
    }
}
