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
 * The iOS-style rubber band (DESIGN.md §9.3): dragging past the top or bottom of a list moves the
 * content with 0.3 of the finger's travel and springs back over 300ms at damping 0.9, instead of
 * Android's stretch or glow. One of these sits in the scaffold, so every list in the app gets it.
 */
class RubberBandState(
    private val density: Float,
    private val scope: kotlinx.coroutines.CoroutineScope,
) {
    val offset = androidx.compose.animation.core.Animatable(0f)
    private val limit = 96f * density

    val connection =
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
            ): androidx.compose.ui.geometry.Offset {
                if (available.y == 0f) return androidx.compose.ui.geometry.Offset.Zero
                // Downward only. Stretching upward moved the whole page, header included, up
                // under the status bar; a list can only be pulled away from its top edge.
                val next = (offset.value + available.y * RESISTANCE).coerceIn(0f, limit)
                scope.launch { offset.snapTo(next) }
                // Consume it so the platform does not also stretch the list.
                return available
            }

            override suspend fun onPostFling(
                consumed: androidx.compose.ui.unit.Velocity,
                available: androidx.compose.ui.unit.Velocity,
            ): androidx.compose.ui.unit.Velocity {
                if (offset.value != 0f) {
                    offset.animateTo(
                        0f,
                        androidx.compose.animation.core.spring(dampingRatio = 0.9f, stiffness = 400f),
                    )
                }
                return androidx.compose.ui.unit.Velocity.Zero
            }
        }

    companion object {
        /** Resistance 0.3: the content moves a third of the finger. */
        const val RESISTANCE = 0.3f
    }
}
