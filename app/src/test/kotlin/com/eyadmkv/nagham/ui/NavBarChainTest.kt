package com.eyadmkv.nagham.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import com.eyadmkv.nagham.ui.components.NavBarSignal
import com.eyadmkv.nagham.ui.components.RubberBandState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The two nested-scroll connections in the scaffold, dispatched in the order the scaffold declares
 * them, because that order is the thing that broke.
 *
 * `NaghamScaffold` declares `.nestedScroll(rubber.connection)` and then
 * `.nestedScroll(signal.connection)`. Post-scroll runs innermost first, so the signal is the inner
 * connection and is offered the leftover before the band consumes it. With the two the other way
 * round, which is how this shipped, the band ate every nonzero leftover and the signal only ever
 * saw zero: the bar could collapse and never come back on a pull at the top.
 *
 * Nothing here reaches into composition, so it cannot see the modifier order for itself. What it
 * holds is the contract each connection must keep given that order, and [theOldOrderStarvesTheBar]
 * shows in executable form why the order is load bearing.
 */
class NavBarChainTest {
    private val density = 3f

    private fun navBar() = NavBarSignal(density)

    private fun band() = RubberBandState(density)

    /**
     * One post-scroll pass down the chain, inner (the signal) first, then outer (the band).
     *
     * The framework hands each outer connection what the inner one left: `available` minus what
     * the inner one returned as consumed. Doing the subtraction here is the whole point, because
     * a connection that returns everything leaves the next one with nothing.
     */
    private fun NavBarSignal.postScrollThroughChain(
        band: RubberBandState,
        consumed: Offset,
        available: Offset,
    ): Offset {
        val signalConsumed = connection.onPostScroll(consumed, available, NestedScrollSource.UserInput)
        return band.connection.onPostScroll(
            consumed,
            available - signalConsumed,
            NestedScrollSource.UserInput,
        )
    }

    /** A downward scroll the list itself consumed: this is what collapses the bar. */
    private fun NavBarSignal.collapseByScrolling(band: RubberBandState) {
        postScrollThroughChain(band, consumed = Offset(0f, -80f), available = Offset.Zero)
        assertTrue("the bar should be collapsed before this test continues", collapsed)
    }

    @Test
    fun aDownwardScrollCollapsesTheBar() {
        val signal = navBar()
        signal.collapseByScrolling(band())
    }

    @Test
    fun aPullAtTheTopBringsTheBarBack() {
        val signal = navBar()
        val band = band()
        signal.collapseByScrolling(band)

        // Nothing left for the list to consume, so this is overscroll at the top: the pull the
        // band draws and the pull the bar comes back on.
        val consumed = signal.postScrollThroughChain(
            band,
            consumed = Offset.Zero,
            available = Offset(0f, 12f),
        )

        assertFalse("a pull at the top brings the bar back", signal.collapsed)
        assertTrue("and the band still draws the same pull", band.offset.value > 0f)
        assertTrue("the pull is consumed so the platform does not also stretch", consumed.y > 0f)
    }

    @Test
    fun theOldOrderStarvesTheBar() {
        val signal = navBar()
        val band = band()
        signal.collapseByScrolling(band)

        // The order this shipped with: the band inside the signal, so the band is offered the
        // leftover first and returns all of it as consumed, which leaves the signal with nothing.
        val pull = Offset(0f, 12f)
        val bandConsumed = band.connection.onPostScroll(
            consumed = Offset.Zero,
            available = pull,
            source = NestedScrollSource.UserInput,
        )
        // The framework hands the outer connection what the inner one left, as both consumed and
        // available: passing Offset.Zero here models a chain that does not exist, and the real one
        // gives the signal the band's consumption to read.
        signal.connection.onPostScroll(
            consumed = bandConsumed,
            available = pull - bandConsumed,
            source = NestedScrollSource.UserInput,
        )

        // One 12px pull is under the 36px the bar needs (12dp at density 3), so the bar stays
        // down. It is not starved forever: the signal now reads the pull, and repeated pulls
        // accumulate until it comes back. What the order costs is the pull itself, every time.
        assertTrue(
            "with the band inside, the signal only sees what the band left and the bar stays " +
                "down for that pull: the order is what NaghamScaffold has to keep",
            signal.collapsed,
        )
    }
}
