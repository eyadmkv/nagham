package com.eyadmkv.nagham.ui.components

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Where the container transform starts: the bounds, in root coordinates, of the artwork the user
 * tapped. The capsule and the album header set it just before they open the player, and the
 * player consumes it once, so a screen opened any other way just fades in
 * (docs/DESIGN.md §motion, mini player → Now Playing).
 */
object ContainerOrigin {
    var rect: Rect? = null

    fun take(): Rect? = rect.also { rect = null }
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
