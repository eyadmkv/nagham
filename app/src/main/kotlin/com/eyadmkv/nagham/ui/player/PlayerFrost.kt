package com.eyadmkv.nagham.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.materials.HazeMaterials
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

/**
 * The real frosted glass the lifted player chrome is built on.
 *
 * Nagham's own `frost()` (ui/components/Frost.kt) is a flat fill: it states plainly that the blur is
 * not in this build, because blurring what sits behind an element needs that content drawn into a
 * layer and drawn back through a render effect. The lifted player is built the other way round:
 * BitChord's Now Playing, transport row, queue, mini player and bars all sit on Haze, and rewriting
 * each of them to a flat fill would stop being a lift.
 *
 * So Haze comes in as a dependency, which is the decision this file records:
 *
 *  - It is Apache-2.0, so it adds nothing to Nagham's GPL-3.0 obligations.
 *  - Real blur is a `RenderEffect`, API 31 and up. Below 31 Haze falls back to a translucent scrim,
 *    which is what Nagham draws today anyway, and Nagham's minSdk is 26, so nothing regresses.
 *  - Nagham's own screens keep `frost()` until they are moved over, so this changes nothing that
 *    already ships. It only exists for the lifted player.
 *
 * [PlayerFrost] is the pair of modifiers the chrome needs: [source] on whatever is behind the
 * chrome, [overlay] on the chrome itself.
 */
object PlayerFrost {

    /** Marks the content that sits behind the frosted chrome. */
    fun Modifier.source(state: HazeState): Modifier = hazeSource(state)

    /**
     * Draws [state]'s captured backdrop, blurred, behind this element.
     *
     * The style is not optional: Haze refuses to draw without a background colour to fall back on
     * where it cannot blur, and the player's chrome sits on a black screen, so the ultra-thin
     * material is the one that matches what the lifted chrome expects.
     */
    @Composable
    fun Modifier.overlay(state: HazeState, style: HazeStyle = HazeMaterials.ultraThin()): Modifier =
        hazeEffect(state, style)
}
