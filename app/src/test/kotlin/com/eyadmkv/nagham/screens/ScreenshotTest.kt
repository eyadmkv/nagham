package com.eyadmkv.nagham.screens

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.eyadmkv.nagham.data.model.Album
import com.eyadmkv.nagham.data.model.Library
import com.eyadmkv.nagham.data.model.Track
import com.eyadmkv.nagham.ui.LibraryState
import com.eyadmkv.nagham.ui.screens.HomeScreen
import com.eyadmkv.nagham.ui.theme.NaghamTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders the real screens at the mockup resolution (1080x2340, 420dpi) so a build can be
 * compared to mockups/screens/ without a device. Output: app/build/screens/<name>.png.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-420dpi")
class ScreenshotTest {

    @get:Rule
    val rule = createComposeRule()

    private val tracks = listOf(
        Track(1, "مريكا وخوف", "مريم صالح", "لخفة", 10, 226_000, 1, 2021, "/x/1.flac", "Music/لخفة/", 0, 1, "audio/flac"),
        Track(2, "روحا", "كاربوك", "روحا", 11, 198_000, 2, 2020, "/x/2.flac", "Music/روحا/", 0, 1, "audio/flac"),
        Track(3, "سهران", "عمرو دياب", "سهران", 12, 244_000, 3, 2022, "/x/3.flac", "Music/سهران/", 0, 1, "audio/flac"),
        Track(4, "سر", "مريم صالح", "سر", 13, 302_000, 4, 2019, "/x/4.flac", "Download/", 0, 1, "audio/flac"),
    )

    private val library = Library(
        tracks = tracks,
        albums = listOf(
            Album(10, "لخفة", "مريم صالح", 2021, 1, 226_000, ""),
            Album(11, "روحا", "كاربوك", 2020, 1, 198_000, ""),
        ),
        artists = emptyList(),
        folders = emptyList(),
        totalBytes = 40_000_000,
        scannedAt = 0,
    )

    private fun save(name: String, bitmap: Bitmap) {
        val dir = File("build/screens").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test
    fun home() {
        rule.setContent {
            NaghamTheme(dynamic = false) {
                HomeScreen(
                    state = LibraryState(permission = true, library = library),
                    arabicDigits = true,
                    onPlay = { _, _ -> },
                    onOpenLibrary = {},
                    onOpenFolders = {},
                    onOpenSettings = {},
                    onRequestPermission = {},
                )
            }
        }
        rule.waitForIdle()
        save("home", rule.onRoot().captureToImage().asAndroidBitmap())
    }
}
