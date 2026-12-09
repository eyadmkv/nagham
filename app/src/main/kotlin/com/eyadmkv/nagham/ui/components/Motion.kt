package com.eyadmkv.nagham.ui.components

import androidx.compose.ui.geometry.Rect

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
