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
import com.eyadmkv.nagham.data.player.Song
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

    private fun shot(name: String, content: @Composable () -> Unit) {
        installNaghamPlayerHost(rule.activity.applicationContext)
        installNaghamAppUi()
        rule.setContent { NaghamTheme(dynamic = false) { content() } }
        rule.mainClock.advanceTimeBy(600)
        rule.waitForIdle()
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
            )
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
        )
    }
}
