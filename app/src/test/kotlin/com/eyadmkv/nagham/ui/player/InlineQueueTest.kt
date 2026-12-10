/*
 * Written for Nagham on 2026-12-10. Covers the queue panel (ui/player/PlayerQueue.kt and
 * QueueSwipeRow.kt, both lifted from BitChord, commit 06b6585, GPL-3.0).
 *
 * The panel itself is BitChord's composable and is unmodified. What Nagham changed is underneath
 * it: the queue it is handed, and the four callbacks it is given. So this asserts the panel does
 * what that wiring claims. A screenshot cannot: the sheet only opens on a tap, and the playing
 * track is not one of its rows.
 */
package com.eyadmkv.nagham.ui.player

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performCustomAccessibilityActionWithLabel
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.LayoutDirection
import com.eyadmkv.nagham.data.player.QueueTier
import com.eyadmkv.nagham.data.player.Song
import com.eyadmkv.nagham.sharedui.resources.Res
import com.eyadmkv.nagham.sharedui.resources.stringResource
import com.eyadmkv.nagham.ui.installNaghamAppUi
import com.eyadmkv.nagham.ui.theme.NaghamTheme
import com.google.common.truth.Truth.assertThat
import dev.chrisbanes.haze.HazeState
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-xxhdpi")
class InlineQueueTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val jumps = mutableListOf<Int>()
    private val removes = mutableListOf<Int>()
    private val moves = mutableListOf<Pair<Int, Int>>()
    private var clears = 0

    private lateinit var clearLabel: String
    private lateinit var handleLabel: String
    private lateinit var removeLabel: String

    /** The row that offers the swipe's Remove, which is how a row leaves the queue by hand. */
    private val offersRemove = object : SemanticsMatcher("offers Remove from queue") {
        override fun matches(node: SemanticsNode): Boolean =
            node.config.getOrNull(SemanticsActions.CustomActions)
                ?.any { it.label == removeLabel } == true
    }

    @Before
    fun installHosts() {
        installNaghamPlayerHost(rule.activity.applicationContext)
        installNaghamAppUi()
    }

    private fun song(id: String, title: String) = Song(
        videoId = id,
        title = title,
        artist = "Someone",
        thumbnailUrl = null,
        queueTier = QueueTier.USER_QUEUE,
    )

    /** The panel as the player hands it the session: a queue in play order, and where it is. */
    private fun panel(queue: List<Song>, currentIndex: Int = 0) {
        rule.setContent {
            clearLabel = stringResource(Res.string.clear)
            handleLabel = stringResource(Res.string.drag_to_reorder)
            removeLabel = stringResource(Res.string.remove_from_queue)
            NaghamTheme(dynamic = false) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    InlineQueue(
                        queue = queue,
                        currentIndex = currentIndex,
                        autoplayEnabled = false,
                        controlsLocked = false,
                        hazeState = HazeState(),
                        onJumpTo = { jumps.add(it) },
                        onRemove = { removes.add(it) },
                        onMove = { from, to -> moves.add(from to to) },
                        onClear = { clears++ },
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    private val threeSongs
        get() = listOf(
            song("a", "First track"),
            song("b", "Second track"),
            song("c", "Third track"),
        )

    @Test
    fun thePanelListsTheQueuesUpcomingEntriesInOrder() {
        panel(threeSongs)
        val second = rule.onNodeWithText("Second track").fetchSemanticsNode().boundsInRoot
        val third = rule.onNodeWithText("Third track").fetchSemanticsNode().boundsInRoot
        assertThat(second.top).isLessThan(third.top)
    }

    /**
     * The playing entry is the player's own row, never a queue row: BitChord's panel lists what is
     * coming, so the session's current entry must not appear in it. A panel handed the playing
     * track as a one-entry queue showed that track here, which is what made it wrong.
     */
    @Test
    fun thePlayingEntryIsNotOneOfTheRows() {
        panel(threeSongs)
        assertThat(rule.onAllNodesWithText("First track").fetchSemanticsNodes()).isEmpty()
    }

    @Test
    fun tappingARowAsksTheSessionToPlayThatEntry() {
        panel(threeSongs)
        rule.onNodeWithText("Third track").performClick()
        assertThat(jumps).containsExactly(2)
    }

    @Test
    fun removeAsksForThatEntriesIndex() {
        panel(listOf(song("a", "First track"), song("b", "Second track")))
        val rows = rule.onAllNodes(offersRemove).fetchSemanticsNodes()
        assertThat(rows).hasSize(1)
        rule.onAllNodes(offersRemove)[0].performCustomAccessibilityActionWithLabel(removeLabel)
        assertThat(removes).containsExactly(1)
    }

    @Test
    fun clearAsksForTheWholeQueueToGo() {
        panel(threeSongs)
        val clear = rule.onAllNodesWithText(clearLabel)
        assertThat(clear.fetchSemanticsNodes()).hasSize(1)
        clear[0].performClick()
        assertThat(clears).isEqualTo(1)
    }

    /** Dragging a row past its neighbour is the reorder the panel offers: one row down, one swap. */
    @Test
    fun draggingARowPastItsNeighbourAsksForTheMove() {
        panel(threeSongs)
        val second = rule.onNodeWithText("Second track").fetchSemanticsNode().boundsInRoot
        val third = rule.onNodeWithText("Third track").fetchSemanticsNode().boundsInRoot
        val rowPitch = third.top - second.top
        val handles = rule.onAllNodesWithContentDescription(handleLabel, useUnmergedTree = true)
        handles[0].performTouchInput {
            down(center)
            moveBy(Offset(0f, 40f))
            moveBy(Offset(0f, rowPitch))
            up()
        }
        rule.waitForIdle()
        assertThat(moves).contains(1 to 2)
    }
}
