package com.eyadmkv.nagham.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.data.model.Track
import com.eyadmkv.nagham.data.player.SongAdapter
import com.eyadmkv.nagham.playback.PlayerUiState
import com.eyadmkv.nagham.ui.player.PlayerScreen
import com.eyadmkv.nagham.ui.player.installNaghamPlayerHost
import com.eyadmkv.nagham.ui.player.playerScreenState
import com.eyadmkv.nagham.ui.screens.QueueScreen
import com.eyadmkv.nagham.ui.theme.NaghamTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Where a time is drawn, not just what it says.
 *
 * A duration is a number run with a colon in it, so the bidi algorithm keeps it in one piece even
 * inside an Arabic paragraph and a bare 3:18 draws in order without help. What it does not keep is
 * a sign: the minus in the player's remaining time is a neutral that took the paragraph's
 * direction and drew after the digits, "2:32-". These read the laid-out glyph positions back off
 * the real composables, because a test on the string passed while the screen was wrong.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-480dpi")
class DurationDirectionTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun t(id: Long, title: String, dur: Long) = Track(
        id = id,
        title = title,
        artist = "مريم صالح",
        album = "لخفة",
        albumId = 10L + id,
        durationMs = dur,
        trackNumber = id.toInt(),
        year = 2021,
        path = "/x/$id.flac",
        relativePath = "Music/لخفة/",
        dateAdded = 12 - id,
        size = 1L,
        mimeType = "audio/flac",
    )

    // The queue from the render fixture: 3:18, 4:04, 5:02, 3:51, 3:34.
    private val queue = listOf(
        t(1, "مريكا وخوف", 226_000),
        t(2, "روحا", 198_000),
        t(3, "سهران", 244_000),
        t(4, "سر", 302_000),
        t(5, "بتوحشني", 231_000),
        t(6, "مشاعر", 214_000),
    )

    // 1:14 played of 3:46, so the scrubber's remaining time is -2:32.
    private val player = PlayerUiState(
        connected = true,
        isPlaying = true,
        title = "مريكا وخوف",
        artist = "مريم صالح",
        positionMs = 74_000,
        durationMs = 226_000,
        hasNext = true,
        hasPrevious = true,
    )

    /** The layout of the node that drew exactly [exact], read off the screen. */
    private fun layoutOf(exact: String): TextLayoutResult {
        // The unmerged tree: a row merges its title, its subtitle and its duration into one node,
        // and the layout action on the merged node only answers for the node's own text.
        val all = rule.onAllNodesWithText(exact, substring = true, useUnmergedTree = true)
        repeat(all.fetchSemanticsNodes().size) { index ->
            val results = mutableListOf<TextLayoutResult>()
            all[index].performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
            results.firstOrNull { it.layoutInput.text.text == exact }?.let { return it }
        }
        throw AssertionError("nothing on screen drew \"$exact\"")
    }

    private fun assertDrawnInOrder(exact: String) {
        val layout = layoutOf(exact)
        val drawn = layout.layoutInput.text.text
        val first = layout.getBoundingBox(0)
        val last = layout.getBoundingBox(drawn.length - 1)
        assert(first.left < last.left) {
            "\"$drawn\" drew right to left: first glyph at x=${first.left}, last at x=${last.left}"
        }
    }

    private fun queueScreen() = rule.setContent {
        NaghamTheme(dynamic = false) {
            QueueScreen(
                queue = queue.map { com.eyadmkv.nagham.data.player.SongAdapter.fromTrack(it) },
                queueIndex = 0,
                player = player, arabicDigits = true, onJump = { }, onClear = {},
                onClose = {}, topInset = 0.dp, bottomPadding = 40.dp,
            )
        }
    }

    /** 3:18 and 5:02 in the queue rows: minutes on the left, seconds on the right. */
    @Test
    fun queueRowDurationsDrawMinutesBeforeSeconds() {
        queueScreen()
        rule.waitForIdle()
        assertDrawnInOrder("٣:١٨")
        assertDrawnInOrder("٥:٠٢")
    }

    /**
     * The header counts the rows still to come: 3:18 + 4:04 + 5:02 + 3:51 + 3:34 = 19:49, which is
     * ١٩ دقيقة. Counting the playing track and the played one as well would read ٢٧.
     */
    @Test
    fun queueHeaderMinutesCountOnlyTheUpcomingRows() {
        queueScreen()
        rule.waitForIdle()
        rule.onAllNodesWithText("١٩ دقيقة", substring = true)[0].fetchSemanticsNode()
        val wrong = rule.onAllNodesWithText("٢٧ دقيقة", substring = true).fetchSemanticsNodes()
        assert(wrong.isEmpty()) { "the header counted rows it should not: ${wrong.size} node(s)" }
    }

    /** The scrubber's remaining time keeps its minus in front: -2:32, not 2:32-. */
    @Test
    fun playerRemainingTimeDrawsItsMinusBeforeTheDigits() {
        rule.setContent {
            NaghamTheme(dynamic = false) {
                installNaghamPlayerHost(rule.activity.applicationContext)
                installNaghamAppUi()
                PlayerScreen(
                    state = playerScreenState(player, SongAdapter.fromTrack(queue.first())),
                    arabicDigits = true,
                    onClose = {}, onToggle = {}, onNext = {}, onPrevious = {},
                    onSeek = {}, onShuffle = {}, onRepeat = {},
                    topInset = 0.dp, bottomInset = 0.dp,
                )
            }
        }
        rule.waitForIdle()
        assertDrawnInOrder("-٢:٣٢")
        assertDrawnInOrder("١:١٤")
    }

    /**
     * The premise, pinned: a bare duration in a right-to-left paragraph already draws in order, so
     * no duration on the rows needs a direction of its own. If Compose ever stops keeping the
     * number run together, this says so instead of the rows going wrong silently.
     */
    @Test
    fun aBareDurationNeedsNoDirectionOfItsOwn() {
        rule.setContent {
            NaghamTheme(dynamic = false) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(Modifier.fillMaxSize()) { Text("٣:١٨") }
                }
            }
        }
        rule.waitForIdle()
        assertDrawnInOrder("٣:١٨")
    }
}
