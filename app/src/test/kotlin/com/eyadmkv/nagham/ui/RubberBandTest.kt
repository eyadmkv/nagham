package com.eyadmkv.nagham.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import com.eyadmkv.nagham.ui.components.RubberBandState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * DESIGN.md §9.3: overscroll moves the content at 0.3 of the finger and never runs away.
 *
 * These run with no dispatcher and no coroutine scope, on purpose. The follow used to be
 * `scope.launch { offset.snapTo(next) }` and this file used to hand it a CoroutineScope on
 * Dispatchers.Unconfined, where `launch` runs inline: the suite passed while the real thing lost
 * travel on a fast drag, because on a real dispatcher the next event reads the value from
 * whichever snapshot has run rather than the one it asked for. There is nothing left for a
 * dispatcher to mask now that the follow is a plain float write, and the only suspend part,
 * the spring back, runs inside onPostFling in the caller's own context.
 */
class RubberBandTest {
    private fun state(density: Float = 3f) = RubberBandState(density)

    private fun RubberBandState.overscroll(px: Float): Offset =
        connection.onPostScroll(
            consumed = Offset.Zero,
            available = Offset(0f, px),
            source = NestedScrollSource.UserInput,
        )

    @Test
    fun overscrollMovesAtResistanceAndIsConsumed() {
        val band = state()
        val consumed = band.overscroll(60f)
        assertEquals("the overscroll is consumed so the platform does not also stretch", 60f, consumed.y, 0.01f)
        assertEquals("60px of finger at 0.3 gives 18px of travel", 18f, band.offset.value, 0.01f)
    }

    @Test
    fun overscrollAccumulatesAndClamps() {
        val band = state(density = 3f)
        band.overscroll(30f)
        band.overscroll(30f)
        assertEquals(18f, band.offset.value, 0.01f)
        // 96dp at density 3 is the ceiling.
        repeat(20) { band.overscroll(60f) }
        assertTrue("rubber band clamped at ${band.offset.value}", band.offset.value <= 288f + 0.01f)
    }

    @Test
    fun aScrollThatFitsDoesNotMoveAnything() {
        val band = state()
        val consumed =
            band.connection.onPostScroll(
                consumed = Offset(0f, -40f),
                available = Offset.Zero,
                source = NestedScrollSource.UserInput,
            )
        assertEquals(Offset.Zero, consumed)
        assertEquals(0f, band.offset.value, 0.01f)
    }

    @Test
    fun theBottomOfAListIsNotSwallowed() {
        val band = state()
        // Finger up past the end: nothing is drawn there, so the leftover has to stay available
        // for the connections outside this one instead of being eaten.
        val consumed = band.overscroll(-60f)
        assertEquals(Offset.Zero, consumed)
        assertEquals(0f, band.offset.value, 0.01f)
    }

    @Test
    fun theFollowDoesNotWaitForADispatcher() {
        val band = state()
        // No coroutine runs between these calls: if the follow is dispatched, the second event
        // still reads the value left by the first and travel is lost.
        band.overscroll(30f)
        band.overscroll(30f)
        assertEquals("both events count", 18f, band.offset.value, 0.01f)
    }
}
