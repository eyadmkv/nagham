/*
 * Written for Nagham on 2026-12-10. Renders the new player (ui/player/PlayerScreen.kt, part of the
 * BitChord port) at the mockup resolution, so the screen can be looked at without a device.
 */
package com.eyadmkv.nagham.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.eyadmkv.nagham.data.settings.LastPlayerScreen
import com.eyadmkv.nagham.ui.player.PlayerSettings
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
import androidx.compose.ui.graphics.asImageBitmap
import com.eyadmkv.nagham.data.player.PlaybackPosition
import com.eyadmkv.nagham.data.player.Song
import com.eyadmkv.nagham.ui.player.LandscapeLyricsPane
import com.eyadmkv.nagham.ui.player.LyricsCredit
import com.eyadmkv.nagham.ui.player.LyricsStatusWithChange
import com.eyadmkv.nagham.ui.player.SyncedLyricsPanel
import com.eyadmkv.nagham.ui.player.artworkMeshColors
import com.eyadmkv.nagham.ui.player.PlayerScreen
import com.eyadmkv.nagham.ui.Localized
import com.eyadmkv.nagham.ui.Locales
import com.eyadmkv.nagham.ui.installNaghamAppUi
import com.eyadmkv.nagham.data.settings.LastPlayerScreen
import com.eyadmkv.nagham.data.settings.PlayerSettings
import com.eyadmkv.nagham.ui.player.LocalLyricNanos
import com.eyadmkv.nagham.ui.player.installNaghamPlayerHost
import com.eyadmkv.nagham.ui.player.PlayerScreenState
import com.eyadmkv.nagham.ui.theme.NaghamTheme
import com.google.common.truth.Truth.assertThat
import org.junit.Before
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

    /** Every capture starts in the app's own language, whatever the test before it left behind. */
    @Before
    fun everyCaptureStartsInTheAppLanguage() {
        HarnessLocale.reset()
    }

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

    /**
     * One fixed instant for the lyric clock. Only its constancy matters: the pane steers from the
     * playhead it was given and holds that reading while the clock does not move.
     */
    private val lyricsShotNanos = 0L

    private fun shot(
        name: String,
        before: () -> Unit = {},
        content: @Composable () -> Unit,
    ) {
        installNaghamPlayerHost(rule.activity.applicationContext)
        installNaghamAppUi()
        before()
        // The strip under the artist keeps a frame clock running for as long as the track is
        // playing, so the compose clock never falls idle and waitForIdle would time out. The
        // render is taken by advancing the clock by hand instead.
        rule.mainClock.autoAdvance = false
        rule.setContent { NaghamTheme(dynamic = false) { content() } }
        repeat(6) { rule.mainClock.advanceTimeBy(200) }
        capture(name)
    }

    /** Draws what is on screen now. The caller owns the clock, so this is the frame it shows. */
    private fun capture(name: String) {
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
        // A full-screen frame is ~10 MB. The suite draws dozens of them in one JVM, so each one
        // goes back as soon as it is on disk instead of waiting for the collector.
        bitmap.recycle()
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

    /**
     * The lyrics surface that ships: the player's own pane, with the words in it.
     *
     * This is the picture the lyrics page has to be drawn against, and it needs to be the same
     * picture every run. While a track plays the highlight is driven by the system clock, so it
     * keeps up with the vocal between the player's own readings, which means the same tree drawn
     * twice lands mid-word in two different places. Pinning the lyric clock to one instant fixes
     * the frame and changes nothing about what the app does: the state is untouched, so this is
     * still a playing player with the pane open at 74 seconds, part-way through a line.
     */
    @Test
    fun playerLyricsPanel() {
        try {
            shot(
                "44-player-lyrics",
                before = { PlayerSettings.setLastPlayerScreen(LastPlayerScreen.LYRICS) },
            ) {
                CompositionLocalProvider(LocalLyricNanos provides { lyricsShotNanos }) {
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
        } finally {
            PlayerSettings.setLastPlayerScreen(LastPlayerScreen.MAIN)
        }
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

    /**
     * The pane with nothing to show, which is the state 1.1.0 could not reach: the chain came back
     * empty, the flag stayed false, and the pane waited on its placeholder for good. This is what a
     * track with no lyrics anywhere looks like now: the status line says so in words, and the pane
     * body stops asking to be waited on.
     */
    @Test
    fun lyricsNone() = shot("57-lyrics-none") {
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
            lyrics = null,
            lyricsUnavailable = true,
        )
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
    fun playerLatin() {
        // The name says en, so the UI has to be English. arabicDigits = false only changes the
        // numerals: the locale still defaulted to Arabic, so this rendered Arabic labels in an RTL
        // layout under Latin metadata.
        val previous = Localized.locale
        Localized.locale = Locales.EN
        try {
            shot("42-player-en") {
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
        } finally {
            Localized.locale = previous
        }
    }

    // ---- artwork: a sleeve that is mostly grey with one strong colour ----

    /** A cover the test draws, so its palette is known rather than found. */
    private fun drawnCover(name: String, base: Int, patch: Int? = null): String {
        val dir = File("build/covers").apply { mkdirs() }
        val file = File(dir, "$name.png")
        val bitmap = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(base)
        if (patch != null) {
            for (x in 300 until 470) for (y in 60 until 230) bitmap.setPixel(x, y, patch)
        }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        return file.absoluteFile.toURI().toString()
    }

    private fun songFrom(title: String, artist: String, album: String, coverUri: String) = Song(
        videoId = "local:1",
        title = title,
        artist = artist,
        thumbnailUrl = coverUri,
        durationText = "4:12",
        albumName = album,
    )

    private fun playingState(coverUri: String) = PlayerScreenState(
        song = songFrom("Midnight Drive", "The Long Way Home", "Night Roads", coverUri),
        isPlaying = true,
        positionMs = 128_000,
        durationMs = 252_000,
        hasNext = true,
        hasPrevious = true,
    )

    private fun coloursOf(coverUri: String): List<Color> {
        val bitmap = BitmapFactory.decodeFile(File(java.net.URI(coverUri)).absolutePath)
        return artworkMeshColors(bitmap.asImageBitmap())
    }

    private fun List<Color>.saturated(): Int = count { colour ->
        val most = maxOf(colour.red, colour.green, colour.blue)
        val least = minOf(colour.red, colour.green, colour.blue)
        most > 0f && (most - least) / most > 0.45f
    }

    private fun coloursText(colours: List<Color>): String = colours.joinToString {
        "#%02X%02X%02X".format((it.red * 255).toInt(), (it.green * 255).toInt(), (it.blue * 255).toInt())
    }

    /**
     * 0046: on a sleeve that is mostly grey with one strong colour, the colour was dropped as a
     * duplicate of the grey it shares a hue with, and the mesh came back four shades of grey.
     *
     * The plain grey sleeve is the control. If the palette pipeline did not run in this harness at
     * all, it would answer the stock fallback colours, which are saturated, and this fails rather
     * than passing quietly.
     */
    @Test
    fun aGreySleeveKeepsItsOneStrongColour() {
        val greys = coloursOf(drawnCover("grey", 0xFF9A9A9A.toInt()))
        val withRed = coloursOf(drawnCover("grey-red", 0xFF9A9A9A.toInt(), 0xFFD2202A.toInt()))
        println("PALETTE grey = " + coloursText(greys))
        println("PALETTE grey-red = " + coloursText(withRed))
        assertThat(greys.saturated()).isEqualTo(0)
        assertThat(withRed.saturated()).isAtLeast(1)
    }

    /** What that sleeve looks like under the player: the mesh drawn from its own colours. */
    @Test
    fun greySleeveMesh() = shot("51-mesh-grey-one-colour") {
        PlayerScreen(
            state = playingState(drawnCover("grey-red", 0xFF9A9A9A.toInt(), 0xFFD2202A.toInt())),
            arabicDigits = false,
            onClose = {},
            onToggle = {},
            onNext = {},
            onPrevious = {},
            onSeek = {},
            onShuffle = {},
            onRepeat = {},
        )
    }

    /**
     * 0049 and 0050: the landscape player between two covers whose palettes differ.
     *
     * A skip fades the old cover out, and because the new sleeve is not decoded yet the mesh goes
     * to the dark fallback before the new one arrives. That is the window 0050 is about (a cover
     * landing mid-fade used to flash the old one back to full) and the one 0049 is about for the
     * blur layers. Frames are captured across the whole window because the decode is real work on
     * a background thread, not clock time.
     */
    @Test
    @Config(sdk = [34], qualifiers = "w780dp-h360dp-480dpi")
    fun landscapeFadeBetweenTwoCovers() {
        val warm = drawnCover("warm", 0xFF8E3B2E.toInt())
        val cool = drawnCover("cool", 0xFF1B3A8A.toInt())
        installNaghamPlayerHost(rule.activity.applicationContext)
        installNaghamAppUi()
        rule.mainClock.autoAdvance = false
        var state by mutableStateOf(playingState(warm))
        rule.setContent {
            NaghamTheme(dynamic = false) {
                PlayerScreen(
                    state = state,
                    arabicDigits = false,
                    onClose = {},
                    onToggle = {},
                    onNext = {},
                    onPrevious = {},
                    onSeek = {},
                    onShuffle = {},
                    onRepeat = {},
                )
            }
        }
        repeat(10) { rule.mainClock.advanceTimeBy(200) }
        capture("52-fade-00-before")
        rule.runOnUiThread { state = playingState(cool) }
        for (frame in 1..12) {
            repeat(2) { rule.mainClock.advanceTimeBy(100) }
            capture("52-fade-%02d".format(frame))
        }
    }

    /**
     * The player's ... sheet for a streamed track, which is the case in the report: share it,
     * keep it offline, the sleep timer. No album row, because a stream has no album screen to go
     * to yet and the sheet never lists an action that goes nowhere. The header names the song, so
     * there is no "More" row inside the More sheet.
     */
    @Test
    fun playerMenuStream() = shot("53-player-menu-stream") {
        com.eyadmkv.nagham.ui.screens.sheets.MoreSheet(
            player = com.eyadmkv.nagham.playback.PlayerUiState(
                connected = true,
                isPlaying = true,
                title = "El Khat Dah Khaty",
                artist = "Cairokee",
                album = "El Khat Dah Khaty",
                artUri = art("sahran"),
                isStream = true,
                mediaId = "24117RN76G",
            ),
            onShare = {},
            onOpenAlbum = null,
            onOpenTimer = {},
            onDownload = {},
            onClose = {},
        )
    }

    /**
     * The same sheet for a file on the phone, where "Go to album" is a real row: it opens
     * Nagham's album screen for the track's own albumId. The handler here is a placeholder
     * because a render cannot navigate; the row is the one the app draws.
     */
    @Test
    fun playerMenuLocal() = shot("54-player-menu-local") {
        com.eyadmkv.nagham.ui.screens.sheets.MoreSheet(
            player = com.eyadmkv.nagham.playback.PlayerUiState(
                connected = true,
                isPlaying = true,
                title = "Midnight Drive",
                artist = "The Long Way Home",
                album = "Night Roads",
                artUri = art("sahran"),
                isStream = false,
                mediaId = "1",
            ),
            onShare = {},
            // What the app passes for a library track: a local file has a playlist entry behind
            // it, so the row is there. Left out, the render would show a shorter sheet than the
            // one a person opens.
            onAddToPlaylist = {},
            onOpenAlbum = {},
            onOpenTimer = {},
            onRemoveDownload = {},
            onClose = {},
        )
    }
}
