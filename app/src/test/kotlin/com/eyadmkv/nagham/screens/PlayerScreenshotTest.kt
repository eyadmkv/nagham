/*
 * Written for Nagham on 2026-12-10. Renders the new player (ui/player/PlayerScreen.kt, part of the
 * BitChord port) at the mockup resolution, so the screen can be looked at without a device.
 */
package com.eyadmkv.nagham.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.eyadmkv.nagham.data.lyrics.LyricLine
import com.eyadmkv.nagham.data.lyrics.LyricWord
import com.eyadmkv.nagham.data.lyrics.Lyrics
import com.eyadmkv.nagham.data.lyrics.LyricsSource
import com.eyadmkv.nagham.data.lyrics.asPaneLines
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.eyadmkv.nagham.data.player.PlaybackPosition
import com.eyadmkv.nagham.data.player.Song
import com.eyadmkv.nagham.ui.player.LandscapeLyricsPane
import com.eyadmkv.nagham.ui.player.LyricsCredit
import com.eyadmkv.nagham.ui.player.LyricsStatusWithChange
import com.eyadmkv.nagham.ui.player.SyncedLyricsPanel
import com.eyadmkv.nagham.ui.player.PlayerScreen
import com.eyadmkv.nagham.ui.installNaghamAppUi
import com.eyadmkv.nagham.ui.player.installNaghamPlayerHost
import com.eyadmkv.nagham.ui.player.PlayerScreenState
import com.eyadmkv.nagham.ui.theme.NaghamTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-480dpi")
class PlayerScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun art(name: String): String =
        File(File("../mockups/art"), "$name.jpg").absoluteFile.toURI().toString()

    private fun song(
        title: String,
        artist: String,
        album: String,
        cover: String,
        durationText: String,
    ) = Song(
        videoId = "local:1",
        title = title,
        artist = artist,
        thumbnailUrl = art(cover),
        durationText = durationText,
        albumName = album,
    )

    private val arabic = PlayerScreenState(
        song = song("مريكا وخوف", "مريم صالح", "لخفة", "lekhfa", "3:46"),
        isPlaying = true,
        positionMs = 74_000,
        durationMs = 226_000,
        hasNext = true,
        hasPrevious = true,
    )

    private val latin = PlayerScreenState(
        song = song("Midnight Drive", "The Long Way Home", "Night Roads", "sahran", "4:12"),
        isPlaying = false,
        positionMs = 128_000,
        durationMs = 252_000,
        hasNext = true,
        hasPrevious = false,
        shuffle = true,
        repeat = 1,
    )

    /** Words as Nagham's parser hands them over: word timings, and silence before a verse. */
    private fun words(vararg pairs: Pair<String, LongRange>) = pairs.map { (text, span) ->
        LyricWord(text = text, startMs = span.first, endMs = span.last)
    }

    private val arabicLyrics = Lyrics(
        source = LyricsSource.Lrclib,
        lines = listOf(
            LyricLine(
                startMs = 68_000,
                endMs = 71_000,
                text = "\u0648\u0645\u0631\u064a\u0643\u0627 \u0648\u062e\u0648\u0641 \u0641\u064a \u0627\u0644\u0639\u064a\u0648\u0646",
                words = words(
                    "\u0648\u0645\u0631\u064a\u0643\u0627" to 68_000L..69_100L,
                    "\u0648\u062e\u0648\u0641" to 69_100L..70_000L,
                    "\u0641\u064a" to 70_000L..70_400L,
                    "\u0627\u0644\u0639\u064a\u0648\u0646" to 70_400L..71_000L,
                ),
            ),
            // A stretch of silence the pane draws as its own blank row.
            LyricLine(
                startMs = 73_500,
                endMs = 77_000,
                text = "\u0628\u0646\u0645\u0634\u064a \u0648\u0631\u0627 \u0627\u0644\u0644\u064a \u0641\u0627\u062a",
                words = words(
                    "\u0628\u0646\u0645\u0634\u064a" to 73_500L..74_600L,
                    "\u0648\u0631\u0627" to 74_600L..75_200L,
                    "\u0627\u0644\u0644\u064a" to 75_200L..75_900L,
                    "\u0641\u0627\u062a" to 75_900L..77_000L,
                ),
            ),
            LyricLine(startMs = 79_000, endMs = 82_000, text = "\u0648\u0646\u0633\u064a\u0646\u0627 \u0627\u0644\u0644\u064a \u062c\u0627\u064a"),
        ),
    )

    private val latinLyrics = Lyrics(
        source = LyricsSource.Lrclib,
        lines = listOf(
            LyricLine(startMs = 122_000, endMs = 126_000, text = "Headlights on an empty road"),
            LyricLine(startMs = 127_000, endMs = 131_000, text = "The night keeps its own time"),
        ),
    )

    private fun shot(name: String, content: @Composable () -> Unit) {
        installNaghamPlayerHost(rule.activity.applicationContext)
        installNaghamAppUi()
        // The strip under the artist keeps a frame clock running for as long as the track is
        // playing, so the compose clock never falls idle and waitForIdle would time out. The
        // render is taken by advancing the clock by hand instead.
        rule.mainClock.autoAdvance = false
        rule.setContent { NaghamTheme(dynamic = false) { content() } }
        repeat(6) { rule.mainClock.advanceTimeBy(200) }
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread {
            try {
                view.draw(Canvas(bitmap))
            } catch (e: Throwable) {
                println("DRAW FAILED: " + e.stackTraceToString())
                throw e
            }
        }
        println("SHOT $name " + view.width + "x" + view.height)
        val dir = File("build/screens").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun playerArabic() = shot("41-player-ar") {
        PlayerScreen(
            state = arabic,
            arabicDigits = true,
            onClose = {},
            onToggle = {},
            onNext = {},
            onPrevious = {},
            onSeek = {},
            onShuffle = {},
            onRepeat = {},
            favourite = true,
            lyrics = arabicLyrics,
        )
    }

    /** The same state with the layout forced left-to-right, to check the transport mirrors back. */
    @Test
    fun playerLtr() = shot("43-player-ltr") {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            PlayerScreen(
                state = arabic,
                arabicDigits = true,
                onClose = {},
                onToggle = {},
                onNext = {},
                onPrevious = {},
                onSeek = {},
                onShuffle = {},
                onRepeat = {},
                favourite = true,
                lyrics = arabicLyrics,
            )
        }
    }

    /** The same words credited to a provider whose terms require a link: lrc.red. */
    private val creditedLyrics = arabicLyrics.copy(source = LyricsSource.LrcRed)

    @Test
    fun playerArabicCredit() = shot("44-player-ar-credit") {
        PlayerScreen(
            state = arabic,
            arabicDigits = true,
            onClose = {},
            onToggle = {},
            onNext = {},
            onPrevious = {},
            onSeek = {},
            onShuffle = {},
            onRepeat = {},
            favourite = true,
            lyrics = creditedLyrics,
        )
    }

    /** The landscape column carries the same credit line, so it is rendered too. */
    @Test
    @Config(sdk = [34], qualifiers = "w780dp-h360dp-480dpi")
    fun playerArabicCreditLandscape() = shot("45-player-ar-credit-landscape") {
        PlayerScreen(
            state = arabic,
            arabicDigits = true,
            onClose = {},
            onToggle = {},
            onNext = {},
            onPrevious = {},
            onSeek = {},
            onShuffle = {},
            onRepeat = {},
            favourite = true,
            lyrics = creditedLyrics,
        )
    }

    /**
     * The pane itself, a word-timed Arabic line held in the middle of its second word.
     *
     * This is the case an RTL row used to lose: the swell on the held word and the bloom behind it
     * are drawn from boxes built between a word's two ends, and on an RTL row the later character
     * has the smaller x, so every box came out inverted and was skipped.
     */
    @Test
    fun lyricsHoldArabic() = shot("46-lyrics-hold-ar") {
        val position = PlaybackPosition().apply { report(74_200, isPlaying = true) }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                SyncedLyricsPanel(
                    lines = arabicLyrics.asPaneLines(),
                    trackKey = "local:1",
                    position = position,
                    looking = false,
                    isPlaying = true,
                    onSeekToLine = {},
                    centerFocus = true,
                )
            }
        }
    }

    /** The same line laid out left to right, to show nothing regressed on that side. */
    @Test
    fun lyricsHoldLtr() = shot("47-lyrics-hold-ltr") {
        val position = PlaybackPosition().apply { report(74_200, isPlaying = true) }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                SyncedLyricsPanel(
                    lines = arabicLyrics.asPaneLines(),
                    trackKey = "local:1",
                    position = position,
                    looking = false,
                    isPlaying = true,
                    onSeekToLine = {},
                    centerFocus = true,
                )
            }
        }
    }

    /**
     * The credit line on its own, which is the composable both layouts draw.
     *
     * The player's portrait strip and its plain landscape player do not draw the status line at
     * all: it lives in the lyrics pane, so a render of the closed player cannot show it. This is
     * that line, with the provider's name as the only underlined part and nothing else changed.
     */
    @Test
    fun lyricsCreditLine() = shot("48-lyrics-credit-line") {
        Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
            LyricsStatusWithChange(
                status = "الكلمات من lrc.red",
                onStatusClick = null,
                credit = LyricsCredit("lrc.red", "https://lrc.red"),
            )
        }
    }

    /** The landscape column the credit actually appears in, drawn as the player draws it. */
    @Test
    @Config(sdk = [34], qualifiers = "w780dp-h360dp-480dpi")
    fun landscapeColumnCredit() = shot("49-landscape-column-credit") {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            LandscapeLyricsPane(
                hasLyrics = true,
                placeholder = "",
                status = "الكلمات من lrc.red",
                credit = LyricsCredit("lrc.red", "https://lrc.red"),
                onStatusClick = null,
                romanizationToggle = {},
                translationToggle = {},
                panel = { m ->
                    Box(m) {
                        Text(
                            "بنمشي ورا اللي فات",
                            color = Color.White,
                            style = androidx.compose.material3.MaterialTheme.typography.headlineSmall,
                        )
                    }
                },
            )
        }
    }

    /** A word-timed Latin line held mid-word: the left-to-right case, where nothing may change. */
    private val latinTimedLyrics = Lyrics(
        source = LyricsSource.LrcRed,
        lines = listOf(
            LyricLine(
                startMs = 122_000,
                endMs = 126_000,
                text = "Headlights on an empty road",
                words = listOf(
                    LyricWord("Headlights", 122_000, 123_100),
                    LyricWord("on", 123_100, 123_600),
                    LyricWord("an", 123_600, 124_000),
                    LyricWord("empty", 124_000, 125_000),
                    LyricWord("road", 125_000, 126_000),
                ),
            ),
            LyricLine(startMs = 127_000, endMs = 131_000, text = "The night keeps its own time"),
        ),
    )

    @Test
    fun lyricsHoldLatin() = shot("50-lyrics-hold-latin") {
        val position = PlaybackPosition().apply { report(124_600, isPlaying = true) }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                SyncedLyricsPanel(
                    lines = latinTimedLyrics.asPaneLines(),
                    trackKey = "local:2",
                    position = position,
                    looking = false,
                    isPlaying = true,
                    onSeekToLine = {},
                    centerFocus = true,
                )
            }
        }
    }

    @Test
    fun playerLatin() = shot("42-player-en") {
        PlayerScreen(
            state = latin,
            arabicDigits = false,
            onClose = {},
            onToggle = {},
            onNext = {},
            onPrevious = {},
            onSeek = {},
            onShuffle = {},
            onRepeat = {},
            lyrics = latinLyrics,
        )
    }
}
