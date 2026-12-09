package com.eyadmkv.nagham.ui.components

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween

/**
 * The navigation transitions, in the same language as the player's sleeve slide (DESIGN.md §9):
 * a push moves 1/12 of the width in the direction of travel with a fade, and a pop mirrors it.
 * Tabs are siblings, so they cross-fade instead of sliding - there is no forward between them.
 *
 * Direction follows the layout: in Arabic a push comes from the left, because that is the end of
 * the line. Reduce motion snaps in every case rather than animating quickly.
 */
object NavMotion {

    /** 1/12 of the width, the offset the sleeve-to-player slide already uses. */
    private const val OFFSET = 12

    /**
     * How deep a route sits: tabs are 0, a detail is 1, the player and the sheets are 2. Only the
     * comparison matters, so a route that is not listed counts as a detail.
     */
    fun depth(route: String?): Int = when {
        route == null -> 0
        route == "home" || route == "library" || route == "search" || route == "settings" -> 0
        route.startsWith("sheet/") || route == "player" || route == "queue" || route == "credits" -> 2
        else -> 1
    }

    fun enter(from: Int, to: Int, reduceMotion: Boolean, rtl: Boolean): EnterTransition {
        if (reduceMotion) return EnterTransition.None
        if (from == to) return fadeIn(tween(200, delayMillis = 30))
        val end = if (rtl) -1 else 1
        val sign = if (to > from) end else -end
        return slideInHorizontally(tween(300)) { it / OFFSET * sign } + fadeIn(tween(300))
    }

    fun exit(from: Int, to: Int, reduceMotion: Boolean, rtl: Boolean): ExitTransition {
        if (reduceMotion) return ExitTransition.None
        if (from == to) return fadeOut(tween(120))
        val end = if (rtl) -1 else 1
        val sign = if (to > from) -end else end
        return slideOutHorizontally(tween(250)) { it / OFFSET * sign } + fadeOut(tween(250))
    }
}
