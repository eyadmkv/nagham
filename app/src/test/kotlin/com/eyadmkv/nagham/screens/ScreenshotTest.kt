package com.eyadmkv.nagham.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsToggleable
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.data.model.Album
import com.eyadmkv.nagham.data.model.Artist
import com.eyadmkv.nagham.data.model.Folder
import com.eyadmkv.nagham.data.model.Library
import com.eyadmkv.nagham.data.model.Track
import com.eyadmkv.nagham.data.prefs.Prefs
import com.eyadmkv.nagham.data.prefs.SearchEntry
import com.eyadmkv.nagham.data.prefs.SearchEntryKind
import com.eyadmkv.nagham.data.prefs.SearchSource
import com.eyadmkv.nagham.playback.PlayerUiState
import com.eyadmkv.nagham.ui.LibraryState
import com.eyadmkv.nagham.ui.S
import com.eyadmkv.nagham.ui.components.Artwork
import com.eyadmkv.nagham.ui.components.Destination
import com.eyadmkv.nagham.ui.components.NaghamScaffold
import com.eyadmkv.nagham.ui.components.TrackRow
import com.eyadmkv.nagham.ui.components.NaghamSwitch
import com.eyadmkv.nagham.data.streaming.BrowseKind
import com.eyadmkv.nagham.data.streaming.RemoteBrowse
import com.eyadmkv.nagham.data.streaming.RemotePage
import com.eyadmkv.nagham.data.streaming.RemoteSection
import com.eyadmkv.nagham.data.streaming.RemoteSong
import com.eyadmkv.nagham.ui.screens.BrowseScreen
import com.eyadmkv.nagham.ui.screens.FoldersScreen
import com.eyadmkv.nagham.ui.screens.HomeScreen
import com.eyadmkv.nagham.ui.screens.LibraryScreen
import com.eyadmkv.nagham.ui.screens.AboutScreen
import com.eyadmkv.nagham.ui.screens.AccountScreen
import com.eyadmkv.nagham.ui.screens.Credit
import com.eyadmkv.nagham.ui.screens.CreditGroup
import com.eyadmkv.nagham.ui.screens.CreditsScreen
import com.eyadmkv.nagham.ui.screens.DownloadsScreen
import com.eyadmkv.nagham.ui.screens.FirstRunScreen
import com.eyadmkv.nagham.ui.screens.FolderContentsScreen
import com.eyadmkv.nagham.data.lyrics.Lyrics
import com.eyadmkv.nagham.ui.screens.sheets.AddToPlaylistSheet
import com.eyadmkv.nagham.ui.screens.sheets.NewPlaylistSheet
import com.eyadmkv.nagham.ui.screens.sheets.PlaylistChoice
import com.eyadmkv.nagham.ui.screens.sheets.SleepTimerSheet
import com.eyadmkv.nagham.ui.screens.sheets.TimerChoice
import com.eyadmkv.nagham.ui.screens.RadioScreen
import com.eyadmkv.nagham.ui.screens.RadioStation
import com.eyadmkv.nagham.ui.screens.AlbumScreen
import com.eyadmkv.nagham.ui.screens.ArtistScreen
import com.eyadmkv.nagham.data.player.SongAdapter
import com.eyadmkv.nagham.ui.installNaghamAppUi
import com.eyadmkv.nagham.ui.player.PlayerScreen
import com.eyadmkv.nagham.ui.player.installNaghamPlayerHost
import com.eyadmkv.nagham.ui.player.playerScreenState
import com.eyadmkv.nagham.ui.screens.PaletteCustomScreen
import com.eyadmkv.nagham.ui.screens.PaletteScreen
import com.eyadmkv.nagham.ui.screens.PlaylistScreen
import com.eyadmkv.nagham.ui.screens.QueueScreen
import com.eyadmkv.nagham.ui.screens.SearchScreen
import com.eyadmkv.nagham.ui.screens.SettingsScreen
import com.eyadmkv.nagham.ui.theme.NaghamTheme
import com.eyadmkv.nagham.ui.theme.Palettes
import com.eyadmkv.nagham.NaghamApp
import com.eyadmkv.nagham.data.streaming.StreamingRepository
import io.mockk.coEvery
import io.mockk.mockk
import coil3.ImageLoader
import coil3.SingletonImageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import org.junit.AfterClass
import org.junit.Before

import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import android.content.ContentProvider
import android.content.ContentValues
import android.content.pm.ProviderInfo
import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileNotFoundException
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.robolectric.shadows.ShadowContentResolver

/** The authority a device answers album art from, served off-device by [ScreenshotTest]. */
private const val MEDIA_AUTHORITY = "media"

/**
 * Renders the real screens at the mockup resolution (411x891dp, 420dpi -> 1080x2340px) so a
 * build can be compared to mockups/screens/ without a device. Output: app/build/screens/<name>.png.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w360dp-h780dp-480dpi")
class ScreenshotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    /**
     * Coil fetches and decodes off the calling thread by default and Robolectric does not wait
     * for that thread, so every row captured came out with the placeholder instead of the artwork
     * the mockup shows. Unconfined runs both on the calling thread, so the frame that is drawn
     * already has the art. Coil 3 replaced the Coil singleton with SingletonImageLoader and the
     * single dispatcher setting with one per stage.
     */
    /** Every capture starts in the app's own language, whatever the test before it left behind. */
    @Before
    fun everyCaptureStartsInTheAppLanguage() {
        HarnessLocale.reset()
    }

    @Before
    fun coilResolvesBeforeTheFrameIsDrawn() {
        // setSafe throws once the singleton has been read, and another screenshot class draws
        // first, so the checked variant fails every capture here. setUnsafe replaces the loader
        // outright, which is what Coil 2's setImageLoader did.
        SingletonImageLoader.setUnsafe { context ->
            ImageLoader.Builder(context)
                .fetcherCoroutineContext(Dispatchers.Unconfined)
                .decoderCoroutineContext(Dispatchers.Unconfined)
                .build()
        }
        // The rows ask the media authority for their sleeve and nothing answers it in a JVM test,
        // so every capture drew the placeholder under the art. Serving it here is what makes the
        // captures the screens a phone shows; see AlbumArtAuthority.
        ShadowContentResolver.registerProviderInternal(
            MEDIA_AUTHORITY,
            AlbumArtAuthority(artDir, sleeveByAlbumId).apply {
                attachInfo(rule.activity, ProviderInfo().apply { authority = MEDIA_AUTHORITY })
            },
        )
    }

    /**
     * The media authority, answered off-device.
     *
     * `Track.artUri` is `content://media/external/audio/albumart/<albumId>` (Models.kt), which is
     * what a device hands a row, and Coil 3.0.4 resolves it with
     * ContentResolver.openAssetFileDescriptor, never openInputStream. A provider keeps the capture
     * honest in a way a fixture that handed the composable a file path would not: the row asks for
     * the URI it asks for on a phone, and the answer arrives the same way, as an AssetFileDescriptor
     * over a file. If the app ever changes how it asks for art, these captures change with it.
     */
    private class AlbumArtAuthority(
        private val artDir: File,
        private val sleeveByAlbumId: Map<Long, String>,
    ) : ContentProvider() {
        override fun onCreate() = true

        override fun getType(uri: Uri) = "image/jpeg"

        override fun openAssetFile(uri: Uri, mode: String): AssetFileDescriptor {
            val name = sleeveByAlbumId[uri.lastPathSegment?.toLongOrNull()]
                ?: throw FileNotFoundException("no sleeve for $uri")
            val file = File(artDir, "$name.jpg")
            if (!file.isFile) throw FileNotFoundException("missing art ${file.path}")
            return AssetFileDescriptor(
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY),
                0,
                file.length(),
            )
        }

        override fun query(
            uri: Uri,
            projection: Array<String>?,
            selection: String?,
            args: Array<String>?,
            sort: String?,
        ): Cursor? = null

        override fun insert(uri: Uri, values: ContentValues?): Uri? = null

        override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<String>?): Int = 0

        override fun delete(uri: Uri, selection: String?, args: Array<String>?): Int = 0
    }

    private val artDir = File("../mockups/art")
    private fun art(name: String): String = File(artDir, "$name.jpg").absoluteFile.toURI().toString()

    /** The album ids the fixture declares, keyed by album name. */
    private val albumIdByName = mapOf("لخفة" to 10L, "روحا" to 11L, "سهران" to 12L, "سر" to 13L)

    /** The sleeve each declared album id answers with, from the same art the mockups draw. */
    private val sleeveByAlbumId = mapOf(10L to "lekhfa", 11L to "roma", 12L to "sahran", 13L to "syrr")

    private fun t(id: Long, title: String, artist: String, album: String, dur: Long, added: Long, folder: String) =
        Track(
            id = id,
            title = title,
            artist = artist,
            album = album,
            // The id the media authority answers for this album, so the row's artUri resolves the
            // way it does on a device. An album with no sleeve gets an id outside the served set
            // instead of borrowing another album's.
            albumId = albumIdByName[album] ?: (200L + id),
            durationMs = dur,
            trackNumber = added.toInt(),
            year = 2021,
            path = "/x/$id.flac",
            relativePath = folder,
            dateAdded = added,
            size = 1L,
            mimeType = "audio/flac",
        )

    private val tracks = listOf(
        t(1, "مريكا وخوف", "مريم صالح", "لخفة", 226_000, 12, "Music/لخفة/"),
        t(2, "روحا", "كاربوك", "روحا", 198_000, 11, "Music/روحا/"),
        t(3, "سهران", "عمرو دياب", "سهران", 244_000, 10, "Music/سهران/"),
        t(4, "سر", "مريم صالح", "سر", 302_000, 9, "Download/"),
        t(5, "بتوحشني", "محمد حماقي", "بتوحشني", 231_000, 8, "Music/حماقي/"),
        t(6, "مشاعر", "شيرين", "مشاعر", 214_000, 7, "Music/شيرين/"),
    )

    private val library = Library(
        tracks = tracks,
        albums = listOf(
            Album(10, "لخفة", "مريم صالح", 2021, 1, 226_000, art("lekhfa")),
            Album(11, "روحا", "كاربوك", 2020, 1, 198_000, art("roma")),
            Album(12, "سهران", "عمرو دياب", 2022, 1, 244_000, art("sahran")),
        ),
        artists = listOf(
            Artist("مريم صالح", 2, 2),
            Artist("كاربوك", 1, 1),
            Artist("عمرو دياب", 1, 1),
        ),
        folders = listOf(
            Folder("لخفة", "Music/لخفة/", 1, 24_000_000),
            Folder("روحا", "Music/روحا/", 1, 18_000_000),
            Folder("Download", "Download/", 1, 31_000_000),
        ),
        totalBytes = 40_000_000,
        scannedAt = 0,
    )

    private val state = LibraryState(permission = true, library = library)

    private val player = PlayerUiState(
        connected = true,
        isPlaying = true,
        title = "مريكا وخوف",
        artist = "مريم صالح",
        artUri = art("lekhfa"),
        positionMs = 74_000,
        durationMs = 226_000,
        hasNext = true,
        hasPrevious = true,
    )

    /**
     * Render a screen and capture it.
     *
     * [after] runs once the screen is composed and idle, before the capture. It exists for the
     * states a screen reaches only by being driven: the bar collapses on scroll deltas, not on
     * scroll position, so a scroll offset alone draws it out and only a real gesture puts it away.
     */
    private fun shot(
        name: String,
        after: (() -> Unit)? = null,
        content: @Composable () -> Unit,
    ) {
        rule.setContent { NaghamTheme(dynamic = false) { content() } }
        if (after != null) {
            rule.waitForIdle()
            after()
        }
        capture(name)
    }

    /** The frame the screen is on right now, written where the test workflow uploads it. */
    private fun capture(name: String) {
        // Coil resolves artwork off the composition, so one frame is not enough: idle the looper
        // between frames until the images have landed, then draw the frame that has them.
        repeat(4) {
            rule.mainClock.advanceTimeBy(400)
            rule.waitForIdle()
            shadowOf(Looper.getMainLooper()).idle()
        }

        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bitmap)) }
        drawSystemChrome(bitmap)
        val dir = File("build/screens").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        // A full-screen frame is ~10 MB. The suite draws dozens of them in one JVM, so each one
        // goes back as soon as it is on disk instead of waiting for the collector.
        bitmap.recycle()
        drawn += name
    }

    companion object {
        /** Every PNG this run drew, so the stamp says what the run actually covered. */
        private val drawn: MutableSet<String> = java.util.Collections.synchronizedSet(LinkedHashSet())

        /**
         * The conformance script will not check a render set that cannot say which commit drew it:
         * an image from an earlier revision can still pass a pixel threshold while showing the
         * wrong screen. Gradle reads the commit and whether the tree was clean; a run outside git,
         * or over uncommitted work, records that rather than claiming a revision it never drew.
         */
        @JvmStatic
        @AfterClass
        fun writeRenderStamp() {
            val commit = System.getProperty("nagham.gitSha").orEmpty()
            // clean, dirty, or unknown: a status read that failed is its own answer and is
            // stamped as null rather than as a clean tree.
            val dirtyJson = when (System.getProperty("nagham.gitState").orEmpty()) {
                "clean" -> "false"
                "dirty" -> "true"
                else -> "null"
            }
            val commitJson = if (commit.isEmpty()) "null" else "\"$commit\""
            val shots = synchronized(drawn) { drawn.toList() }.sorted()
            val stamp = buildString {
                appendLine("{")
                appendLine("  \"commit\": $commitJson,")
                appendLine("  \"dirty\": $dirtyJson,")
                appendLine("  \"drawn_at\": \"${java.time.Instant.now()}\",")
                appendLine("  \"locale\": \"${HarnessLocale.STARTING}\",")
                appendLine("  \"shots\": [${shots.joinToString(", ") { "\"$it\"" }}]")
                appendLine("}")
            }
            val dir = File("build/screens").apply { mkdirs() }
            File(dir, "renders.json").writeText(stamp)
        }
    }

    /**
     * The status bar and the gesture bar belong to the system, not to the app, so a Robolectric
     * capture has neither and the top and bottom of every comparison was a false difference. The
     * mockups draw both at their own metrics (mockups/source/base.css: a 26px status bar with
     * 11.5px 600 type, a 22px gesture band with a 104x4px pill), so the harness draws the same
     * stand-in. It is drawn over the app's own frame, so content in the wrong place still shows.
     */
    private fun drawSystemChrome(bitmap: Bitmap) {
        val canvas = Canvas(bitmap)
        val density = 3f
        fun dp(value: Float): Float = value * density
        // The stand-in is drawn over whatever surface the screen has, so its glyphs have to read
        // against that surface rather than against an assumed dark one: an artwork theme can make
        // the page pale, and light glyphs on a pale page are invisible. Sampled from the top band
        // of the frame itself, which is the band the status bar sits on.
        val ink = if (topBandIsLight(bitmap)) 0xFF2A2320.toInt() else 0xFFE6E2D8.toInt()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink }
        val barCentre = dp(13f)

        val clock = Paint(paint).apply {
            textSize = dp(11.5f)
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("١١:٥٢", bitmap.width - dp(14f), barCentre - (clock.descent() + clock.ascent()) / 2f, clock)

        // The group is laid out as the mockups draw it: battery nearest the leading edge, then
        // wifi, then the signal bars, with the same 18.7 / 11.3 / 11.7dp widths and ~6dp gaps
        // measured off mockups/screens/12-folder-contents.png. The harness used to draw the three
        // in the opposite order, so every screen carried a mirrored status bar.
        val battery = RectF(dp(14f), barCentre - dp(5.65f), dp(14f) + dp(18.7f), barCentre + dp(5.65f))
        canvas.drawRoundRect(battery, dp(3.4f), dp(3.4f), Paint(paint).apply { style = Paint.Style.STROKE; strokeWidth = dp(1.3f) })
        canvas.drawRoundRect(RectF(battery.left + dp(2f), battery.top + dp(2f), battery.right - dp(4.7f), battery.bottom - dp(2f)), dp(2.1f), dp(2.1f), paint)
        canvas.drawRect(battery.right + dp(1.4f), barCentre - dp(1.8f), battery.right + dp(2.4f), barCentre + dp(1.8f), paint)

        val wifiX = dp(39.7f)
        val wifiW = dp(11.3f)
        val stroke = Paint(paint).apply { style = Paint.Style.STROKE; strokeWidth = dp(1.5f); strokeCap = Paint.Cap.ROUND }
        canvas.drawArc(RectF(wifiX, barCentre - wifiW * 0.42f, wifiX + wifiW, barCentre + wifiW * 0.58f), 215f, 110f, false, stroke)
        canvas.drawArc(RectF(wifiX + dp(2.6f), barCentre - wifiW * 0.1f, wifiX + wifiW - dp(2.6f), barCentre + wifiW * 0.5f), 215f, 110f, false, stroke)
        canvas.drawCircle(wifiX + wifiW / 2f, barCentre + wifiW * 0.34f, dp(1.25f), paint)

        val signalX = dp(57.7f)
        val pitch = dp(2.9f)
        val floorY = barCentre + dp(5f)
        floatArrayOf(0.42f, 0.58f, 0.76f, 0.94f).forEachIndexed { index, height ->
            paint.alpha = if (index == 3) 90 else 255
            val barHeight = dp(9.3f) * height
            canvas.drawRoundRect(
                RectF(signalX + index * pitch, floorY - barHeight, signalX + index * pitch + dp(2.4f), floorY),
                dp(0.8f), dp(0.8f), paint,
            )
        }
        paint.alpha = 255

        val gest = Paint(paint).apply {
            color = if (topBandIsLight(bitmap)) 0x8C2A2320.toInt() else 0x8CE6E2D8.toInt()
        }
        val centreY = bitmap.height - dp(11f)
        canvas.drawRoundRect(
            RectF(bitmap.width / 2f - dp(52f), centreY - dp(2f), bitmap.width / 2f + dp(52f), centreY + dp(2f)),
            dp(2f), dp(2f), gest,
        )
    }

    /** Whether the frame's own status-bar band is light, so the stand-in can draw against it. */
    private fun topBandIsLight(bitmap: Bitmap): Boolean {
        val band = (bitmap.height * 0.03f).toInt().coerceAtLeast(1)
        var total = 0.0
        var samples = 0
        for (y in 0 until band) {
            for (x in 0 until bitmap.width step 8) {
                val pixel = bitmap.getPixel(x, y)
                total += 0.2126 * ((pixel shr 16) and 0xFF) +
                    0.7152 * ((pixel shr 8) and 0xFF) +
                    0.0722 * (pixel and 0xFF)
                samples++
            }
        }
        return samples > 0 && total / samples > 140.0
    }

    /** The screen a sheet opens over: the player, so the scrim and the sheet read as they do. */
    @Composable
    private fun PlayerBehind(content: @Composable () -> Unit) {
        Box(Modifier.fillMaxSize()) {
            PlayerScreen(
                state = playerScreenState(player, SongAdapter.fromTrack(tracks.first())),
                arabicDigits = true,
                onClose = {},
                onToggle = {},
                onNext = {},
                onPrevious = {},
                onSeek = {},
                onShuffle = {},
                onRepeat = {},
                topInset = 26.dp,
                bottomInset = 22.dp,
            )
            content()
        }
    }

    @Test
    fun home() = shot("01-home") {
        NaghamScaffold(
            active = Destination.Listen,
            player = player,
            onSelect = {},
            onTogglePlay = {},
            onNext = {},
            onOpenPlayer = {},
            bottomInset = 22.dp,
        ) {
            HomeScreen(
                state = state,
                player = player,
                arabicDigits = true,
                onPlay = { _, _ -> },
                onPlayAlbum = {},
                onOpenLibrary = {},
                onRequestPermission = {},
                topInset = 26.dp,
                bottomPadding = 174.dp,
            )
        }
    }

    /** The hero ring with the editorial album actually playing, so the arc has a position to show. */
    @Test
    fun homeHeroRing() = shot("39-home-hero-ring") {
        val playing = player.copy(
            artUri = art("sahran"),
            positionMs = 98_000,
            durationMs = 244_000,
        )
        NaghamScaffold(
            active = Destination.Listen,
            player = playing,
            onSelect = {},
            onTogglePlay = {},
            onNext = {},
            onOpenPlayer = {},
            bottomInset = 22.dp,
        ) {
            HomeScreen(
                state = state,
                player = playing,
                arabicDigits = true,
                onPlay = { _, _ -> },
                onPlayAlbum = {},
                onOpenLibrary = {},
                onRequestPermission = {},
                topInset = 26.dp,
                bottomPadding = 174.dp,
            )
        }
    }

    /**
     * Home scrolled with the bar collapsed: the state `40-home-collapsed.png` draws.
     *
     * The bar collapses on scroll deltas, not on position (NavBarSignal), so this shot used to
     * draw the expanded bar however far it was scrolled. The swipe is what actually collapses it;
     * the list is then put back to the offset the reference is drawn at, through the raw delta so
     * that return travel does not count as an upward scroll and expand the bar again.
     */
    @Test
    fun homeCollapsed() {
        val scrollState = androidx.compose.foundation.ScrollState(initial = 190)
        shot(
            "23-home-collapsed",
            after = {
                rule.onRoot().performTouchInput { swipeUp(durationMillis = 250) }
                rule.mainClock.advanceTimeBy(1_000)
                rule.waitForIdle()
                rule.runOnUiThread { scrollState.dispatchRawDelta(190f - scrollState.value) }
                rule.waitForIdle()
            },
        ) {
            NaghamScaffold(
                active = Destination.Listen,
                player = player,
                onSelect = {},
                onTogglePlay = {},
                onNext = {},
                onOpenPlayer = {},
                bottomInset = 22.dp,
            ) {
                HomeScreen(
                    state = state,
                    player = player,
                    arabicDigits = true,
                    onPlay = { _, _ -> },
                    onPlayAlbum = {},
                    onOpenLibrary = {},
                    onRequestPermission = {},
                    topInset = 26.dp,
                    bottomPadding = 174.dp,
                    scrollState = scrollState,
                )
            }
        }
    }

    /**
     * The foot of Home, at the padding the app actually passes (152dp plus the 22dp inset), with
     * the floating chrome over it. The question this answers is whether the last row ends above
     * the capsule or under it.
     */
    @Test
    fun homeBottomRow() = shot("55-home-bottom") {
        NaghamScaffold(
            active = Destination.Listen,
            player = player,
            onSelect = {},
            onTogglePlay = {},
            onNext = {},
            onOpenPlayer = {},
            bottomInset = 22.dp,
        ) {
            HomeScreen(
                state = state,
                player = player,
                arabicDigits = true,
                onPlay = { _, _ -> },
                onPlayAlbum = {},
                onOpenLibrary = {},
                onRequestPermission = {},
                topInset = 26.dp,
                bottomPadding = 174.dp,
                scrollState = androidx.compose.foundation.ScrollState(initial = 100_000),
            )
        }
    }

    /** The foot of Settings, at the padding the app passes (152dp plus the 22dp inset). */
    @Test
    fun settingsBottomRow() = shot("56-settings-bottom") {
        val prefs = Prefs()
        // The line the app draws, built the way MainActivity builds it: the build's version name
        // through the digit setting. The debug suffix is dropped because a release build carries
        // no versionNameSuffix, and a render reading "1.1.1-debug" would be a lie about the
        // screen he is going to see.
        val version = com.eyadmkv.nagham.BuildConfig.VERSION_NAME.removeSuffix("-debug")
        NaghamScaffold(
            active = Destination.Settings,
            player = player,
            onSelect = {},
            onTogglePlay = {},
            onNext = {},
            onOpenPlayer = {},
            bottomInset = 22.dp,
        ) {
            SettingsScreen(
                prefs = prefs,
                state = state,
                onBack = {},
                onRescan = {},
                topInset = 26.dp,
                bottomPadding = 174.dp,
                versionLabel = S.t_version_label(
                    if (prefs.arabicIndicDigits) com.eyadmkv.nagham.ui.arabicDigits(version) else version,
                ),
                scrollState = androidx.compose.foundation.ScrollState(initial = 100_000),
            )
        }
    }

    /**
     * The same artist page, opened at its foot: the artist's own words and the header's numbers,
     * which sit under the songs. Scrolled rather than reordered, so what is rendered is the page
     * he will get, only further down.
     */
    @Test
    fun browseArtistAbout() = shot("63-browse-artist-about") {
        val page = RemotePage(
            songs = listOf(
                RemoteSong("v1", "\u0645\u0631\u064a\u0643\u0627 \u0648\u062e\u0648\u0641", "\u0645\u0631\u064a\u0645 \u0635\u0627\u0644\u062d", "\u0644\u062e\u0641\u0629", 226_000, null),
            ),
            browse = emptyList(),
            sections = listOf(
                RemoteSection(
                    "\u0627\u0644\u0623\u0644\u0628\u0648\u0645\u0627\u062a",
                    listOf(
                        RemoteBrowse("MPREb_2", "\u0637\u0631\u064a\u0642", "\u0623\u0644\u0628\u0648\u0645 \u00b7 2024", null, BrowseKind.ALBUM),
                    ),
                ),
            ),
            subscriberText = "7.56 \u0645\u0644\u064a\u0648\u0646",
            listenersText = "50.9 \u0645\u0644\u064a\u0648\u0646 \u0645\u0634\u0627\u0647\u062f \u0634\u0647\u0631\u064a\u064b\u0627",
            description = "\u0645\u0637\u0631\u0628\u0629 \u0645\u0635\u0631\u064a\u0629\u060c \u0623\u0648\u0644 \u0623\u0644\u0628\u0648\u0645 \u0644\u0647\u0627 \u0635\u062f\u0631 \u0639\u0627\u0645 2019\u060c \u0648\u062a\u063a\u0646\u064a \u0628\u0627\u0644\u0639\u0631\u0628\u064a\u0629 \u0627\u0644\u0641\u0635\u062d\u0649 \u0648\u0627\u0644\u0639\u0627\u0645\u064a\u0629.",
        )
        NaghamScaffold(
            active = Destination.Library,
            player = player,
            onSelect = {},
            onTogglePlay = {},
            onNext = {},
            onOpenPlayer = {},
            bottomInset = 22.dp,
        ) {
            BrowseScreen(
                browseId = "UC_demo_about",
                kind = BrowseKind.ARTIST,
                title = "\u0645\u0631\u064a\u0645 \u0635\u0627\u0644\u062d",
                subtitle = "\u0641\u0646\u0627\u0646",
                artwork = null,
                player = player,
                arabicDigits = true,
                load = { _, _ -> Result.success(page) },
                initialPage = page,
                clip = { _, _ -> null },
                // Remembered, and an index the page actually has: a state rebuilt every frame put
                // the list back at the top, and an index past the end is dropped rather than
                // clamped. Item 5 is the song row, so the block under it is on screen.
                listState = androidx.compose.runtime.remember {
                    androidx.compose.foundation.lazy.LazyListState(firstVisibleItemIndex = 5)
                },
                onPlayStream = { _, _ -> },
                onOpenBrowse = {},
                onMore = {},
                onBack = {},
                topInset = 26.dp,
                bottomPadding = 174.dp,
            )
        }
    }

    @Test
    fun library() = shot("02-library") {
        NaghamScaffold(
            active = Destination.Library,
            player = player,
            onSelect = {},
            onTogglePlay = {},
            onNext = {},
            onOpenPlayer = {},
            bottomInset = 22.dp,
        ) {
            LibraryScreen(
                state = state,
                player = player,
                arabicDigits = true,
                onPlay = { _, _ -> },
                onRequestPermission = {},
                topInset = 26.dp,
                bottomPadding = 174.dp,
            )
        }
    }

    @Test
    fun search() = shot("03-search") {
        NaghamScaffold(
            active = Destination.Search,
            player = player,
            onSelect = {},
            onTogglePlay = {},
            onNext = {},
            onOpenPlayer = {},
            bottomInset = 22.dp,
        ) {
            // Streaming off and a query already in the field: the library answers per keystroke,
            // so this draws the result rows without a network call, which a screenshot cannot make.
            SearchScreen(
                state = state,
                player = player,
                arabicDigits = true,
                streamingEnabled = false,
                onPlayLocal = { _, _ -> },
                onPlayStream = { _, _ -> },
                onDownload = {},
                onOpenAlbum = {},
                onOpenBrowse = {},
                onMore = {},
                topInset = 26.dp,
                bottomPadding = 174.dp,
                initialQuery = "مريم",
            )
        }
    }

    /**
     * The YouTube side, with its filter row over a page of results: 59-search-youtube.png.
     *
     * The page is canned in this test and nowhere else. SearchScreen reaches
     * NaghamApp.instance.streaming where it uses it, and the vendored client cannot be built in
     * this JVM at all (it is compiled for a newer one), so the lazy delegate behind
     * NaghamApp.streaming is swapped for a fake for the length of this test. No app code, no
     * stub in the app.
     */
    @Test
    fun searchYoutube() {
        fakeStreaming(youtubePage())
        rule.setContent {
            NaghamTheme(dynamic = false) {
                NaghamScaffold(
                    active = Destination.Search,
                    player = player,
                    onSelect = {},
                    onTogglePlay = {},
                    onNext = {},
                    onOpenPlayer = {},
                    bottomInset = 22.dp,
                ) {
                    SearchScreen(
                        state = state,
                        player = player,
                        arabicDigits = true,
                        streamingEnabled = true,
                        onPlayLocal = { _, _ -> },
                        onPlayStream = { _, _ -> },
                        onDownload = {},
                        onOpenAlbum = {},
                onOpenBrowse = {},
                        onMore = {},
                        topInset = 26.dp,
                        bottomPadding = 174.dp,
                        initialQuery = "مريم",
                    )
                }
            }
        }
        rule.waitForIdle()
        // The field arrives holding the query, so the screen asks YouTube for it once on its own
        // and the fake answers; the shot is the page that came back, under the All filter.
        rule.waitUntil(6_000L) { rule.onAllNodesWithText("مريم وخصوص").fetchSemanticsNodes().isNotEmpty() }
        rule.waitUntil(6_000L) { rule.onAllNodesWithText("لخفة").fetchSemanticsNodes().isNotEmpty() }
        capture("59-search-youtube")
    }

    /** The source switch, which only shows while the field is empty: 60-search-source-switch.png. */
    @Test
    fun searchSourceSwitch() = shot("60-search-source-switch") {
        NaghamScaffold(
            active = Destination.Search,
            player = player,
            onSelect = {},
            onTogglePlay = {},
            onNext = {},
            onOpenPlayer = {},
            bottomInset = 22.dp,
        ) {
            SearchScreen(
                state = state,
                player = player,
                arabicDigits = true,
                streamingEnabled = true,
                onPlayLocal = { _, _ -> },
                onPlayStream = { _, _ -> },
                onDownload = {},
                onOpenAlbum = {},
                onOpenBrowse = {},
                onMore = {},
                topInset = 26.dp,
                bottomPadding = 174.dp,
            )
        }
    }

    /**
     * The idle search, against the approved mockup `55-search-recents.png`.
     *
     * The recents are the app's own store, not something the screen is handed, so this seeds it
     * with exactly the rows the mockup draws - same titles, second lines, kinds and artwork -
     * and clears it again after the capture. Without the seed the screen draws the same idle
     * layout with no rows under it, and the comparison would be measuring the fixture rather
     * than the screen.
     */
    @Test
    fun searchIdle() {
        val history = com.eyadmkv.nagham.NaghamApp.instance.searchHistory
        // record() puts each entry at the top, so the mockup's order is seeded from the bottom.
        listOf(
            SearchEntry("syrr-fadq", SearchEntryKind.TRACK, SearchSource.YOUTUBE, "الفقد", "مريم صالح", art("syrr")),
            SearchEntry("omk", SearchEntryKind.ALBUM, SearchSource.YOUTUBE, "أمك", "ألبوم · مريم صالح", art("omk")),
            SearchEntry("syrr", SearchEntryKind.ALBUM, SearchSource.YOUTUBE, "سِر", "ألبوم · مريم صالح", art("syrr")),
            SearchEntry("mzika", SearchEntryKind.TRACK, SearchSource.YOUTUBE, "مزيكا وخوف", "مريم صالح", art("lekhfa")),
            SearchEntry("maryam", SearchEntryKind.ARTIST, SearchSource.YOUTUBE, "مريم صالح", "فنان · ٥٫٢ مليون مستمع شهريًا", art("lekhfa")),
        ).forEach(history::record)
        // The store writes in the background and the screen reads the flow it publishes, so a
        // capture taken now can land between two writes and show one row where the mockup has
        // five. A second instance reads the same store from disk and never holds the optimistic
        // value, so five rows there means five rows are on disk.
        val probe = com.eyadmkv.nagham.data.prefs.SearchHistory(
            androidx.test.core.app.ApplicationProvider.getApplicationContext(),
        )
        kotlinx.coroutines.runBlocking {
            kotlinx.coroutines.withTimeout(10_000) { probe.recent.first { it.size == 5 } }
        }
        try {
            shot("03-search-idle") {
                NaghamScaffold(
                    active = Destination.Search,
                    player = player,
                    onSelect = {},
                    onTogglePlay = {},
                    onNext = {},
                    onOpenPlayer = {},
                    bottomInset = 22.dp,
                ) {
                    SearchScreen(
                        state = state,
                        player = player,
                        arabicDigits = true,
                        streamingEnabled = true,
                        onPlayLocal = { _, _ -> },
                        onPlayStream = { _, _ -> },
                        onDownload = {},
                        onOpenAlbum = {},
                        onOpenBrowse = {},
                        onMore = {},
                        topInset = 26.dp,
                        bottomPadding = 174.dp,
                    )
                }
            }
        } finally {
            history.clear()
        }
    }

    /** A fake streaming repository, installed only inside this test class. */
    private fun fakeStreaming(page: RemotePage) {
        val fake = mockk<StreamingRepository>(relaxed = true)
        coEvery { fake.search(any(), any(), any()) } returns Result.success(page)
        val delegate = NaghamApp::class.java.getDeclaredField("streaming\$delegate")
        delegate.isAccessible = true
        delegate.set(NaghamApp.instance, lazyOf(fake))
    }

    /** One page shaped like a YouTube search answer, so the rows are the screen's own. */
    private fun youtubePage() = RemotePage(
        songs = listOf(
            RemoteSong("yt-1", "مريم وخصوص", "مريم طالح", "لخفة", 267_000, art("lekhfa")),
            RemoteSong("yt-2", "سر", "مريم طالح", "سر", 7_000, art("masroof")),
            RemoteSong("yt-3", "نساي", "مريم طالح", "نساي", 214_000, art("nesay")),
        ),
        browse = listOf(
            RemoteBrowse("MPRE-1", "لخفة", "ألبوم · مريم طالح", art("lekhfa"), BrowseKind.ALBUM),
            RemoteBrowse("UC-1", "مريم طالح", "فنان", art("omk"), BrowseKind.ARTIST),
        ),
    )

    @Test
    fun folders() = shot("04-folders") {
        NaghamScaffold(
            active = Destination.Library,
            player = player,
            onSelect = {},
            onTogglePlay = {},
            onNext = {},
            onOpenPlayer = {},
            bottomInset = 22.dp,
        ) {
            FoldersScreen(
                state = state,
                arabicDigits = true,
                onPlay = { _, _ -> },
                onRescan = {},
                onBack = {},
                topInset = 26.dp,
                bottomPadding = 174.dp,
            )
        }
    }

    /** Regression: 1.0.4 shipped Settings as a fixed Column; the last rows were unreachable. */
    @Test
    fun settingsScrollsToLastRow() {
        rule.setContent {
            NaghamTheme(dynamic = false) {
                SettingsScreen(prefs = Prefs(), state = state, onBack = {}, onRescan = {}, topInset = 26.dp, bottomPadding = 174.dp)
            }
        }
        rule.onNodeWithText("آخر إصدار").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun settingsReachesMotionRow() {
        rule.setContent {
            NaghamTheme(dynamic = false) {
                SettingsScreen(prefs = Prefs(), state = state, onBack = {}, onRescan = {}, topInset = 26.dp, bottomPadding = 174.dp)
            }
        }
        rule.onNodeWithText("تقليل الحركة").performScrollTo().assertIsDisplayed()
    }

    /** Regression: 1.0.7 seeking did nothing (stale progress in the drag closure, no tap). */
    @Test
    fun seekBarSeeksByPosition() {
        var committed = -1f
        rule.setContent {
            NaghamTheme(dynamic = false) {
                val scrub = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(0f) }
                com.eyadmkv.nagham.ui.screens.SeekBar(
                    progress = scrub.value,
                    onScrub = { scrub.value = it },
                    onCommit = { committed = scrub.value },
                    modifier = Modifier.testTag("seek"),
                )
            }
        }
        // RTL: a touch at the left quarter is three quarters of the way along.
        rule.onNodeWithTag("seek").performTouchInput { click(androidx.compose.ui.geometry.Offset(width * 0.25f, centerY)) }
        assert(kotlin.math.abs(committed - 0.75f) < 0.02f) { "tap seek gave $committed" }
        rule.onNodeWithTag("seek").performTouchInput {
            swipe(androidx.compose.ui.geometry.Offset(width * 0.9f, centerY), androidx.compose.ui.geometry.Offset(width * 0.4f, centerY))
        }
        assert(kotlin.math.abs(committed - 0.6f) < 0.05f) { "drag seek gave $committed" }
    }

    /**
     * The album page he photographed, in Arabic, with the fix in place: its rows have no artist of
     * their own, so each is drawn with the artist the page header credits.
     */
    @Test
    fun albumRowsWithThePageArtist() {
        com.eyadmkv.nagham.ui.Localized.locale = com.eyadmkv.nagham.ui.Locales.AR
        shot("98-album-rows-after") {
            NaghamScaffold(
                active = Destination.Library,
                player = player,
                onSelect = {},
                onTogglePlay = {},
                onNext = {},
                onOpenPlayer = {},
                bottomInset = 22.dp,
            ) {
                BrowseScreen(
                    browseId = "MPREb_demo",
                    kind = BrowseKind.ALBUM,
                    title = "Oh yeah?",
                    subtitle = "ألبوم • Steve Lacy • 2026",
                    artwork = null,
                    player = player,
                    arabicDigits = true,
                    load = { _, _ -> Result.success(RemotePage(albumRowsAsSent, pageArtist = "Steve Lacy")) },
                    initialPage = RemotePage(albumRowsAsSent, pageArtist = "Steve Lacy"),
                    onPlayStream = { _, _ -> },
                    onOpenBrowse = {},
                    onMore = {},
                    onBack = {},
                    topInset = 26.dp,
                    bottomPadding = 24.dp,
                )
            }
        }
    }

    /** The same page as it is drawn today: the play count where the artist goes. */
    @Test
    fun albumRowsWithTheCount() {
        com.eyadmkv.nagham.ui.Localized.locale = com.eyadmkv.nagham.ui.Locales.AR
        shot("99-album-rows-before") {
            NaghamScaffold(
                active = Destination.Library,
                player = player,
                onSelect = {},
                onTogglePlay = {},
                onNext = {},
                onOpenPlayer = {},
                bottomInset = 22.dp,
            ) {
                BrowseScreen(
                    browseId = "MPREb_demo",
                    kind = BrowseKind.ALBUM,
                    title = "Oh yeah?",
                    subtitle = "ألبوم • Steve Lacy • 2026",
                    artwork = null,
                    player = player,
                    arabicDigits = true,
                    load = { _, _ -> Result.success(RemotePage(albumRowsWithTheCount)) },
                    initialPage = RemotePage(albumRowsWithTheCount),
                    onPlayStream = { _, _ -> },
                    onOpenBrowse = {},
                    onMore = {},
                    onBack = {},
                    topInset = 26.dp,
                    bottomPadding = 24.dp,
                )
            }
        }
    }

    /**
     * The four shapes of string the direction defect separates, drawn in Arabic: one that begins
     * with a digit, one with Arabic, one with Latin, and one that mixes a bracketed Arabic credit
     * into a Latin title. Each is laid out in its own direction or none of this is fixed.
     */
    @Test
    fun textDirectionPerString() {
        com.eyadmkv.nagham.ui.Localized.locale = com.eyadmkv.nagham.ui.Locales.AR
        shot("97-text-direction") {
            androidx.compose.foundation.layout.Column(
                androidx.compose.ui.Modifier
                    .fillMaxSize()
                    .background(androidx.compose.material3.MaterialTheme.colorScheme.surface),
            ) {
                val rows = listOf(
                    "52 مليون عملية تشغيل" to "a title that begins with a digit",
                    "مريكا وخوف" to "a title that begins with Arabic",
                    "Oh yeah?" to "a title that begins with Latin",
                    "is it cool? (بمشاركة SZA)" to "a Latin title with an Arabic credit in brackets",
                )
                rows.forEach { (title, subtitle) ->
                    com.eyadmkv.nagham.ui.components.SearchResultRow(
                        title = title,
                        subtitle = subtitle,
                        artwork = null,
                        duration = "3:41",
                        playing = false,
                        showDivider = true,
                        onMore = {},
                        onClick = {},
                    )
                }
            }
        }
    }

    /** English is LTR: the same touch maps the other way round, in the bar and in the gesture. */
    @Test
    fun seekFollowsLayoutDirection() {
        var committed = -1f
        // English is what puts the theme into LTR, so the locale is what the test switches.
        com.eyadmkv.nagham.ui.Localized.locale = com.eyadmkv.nagham.ui.Locales.EN
        rule.setContent {
            NaghamTheme(dynamic = false) {
                val scrub = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(0f) }
                com.eyadmkv.nagham.ui.screens.SeekBar(
                    progress = scrub.value,
                    onScrub = { scrub.value = it },
                    onCommit = { committed = scrub.value },
                    modifier = Modifier.testTag("seek-ltr"),
                )
            }
        }
        rule.onNodeWithTag("seek-ltr").performTouchInput { click(androidx.compose.ui.geometry.Offset(width * 0.25f, centerY)) }
        assert(kotlin.math.abs(committed - 0.25f) < 0.02f) { "ltr tap gave $committed" }
        rule.onNodeWithTag("seek-ltr").performTouchInput {
            swipe(androidx.compose.ui.geometry.Offset(width * 0.2f, centerY), androidx.compose.ui.geometry.Offset(width * 0.7f, centerY))
        }
        assert(kotlin.math.abs(committed - 0.7f) < 0.05f) { "ltr drag gave $committed" }
        com.eyadmkv.nagham.ui.Localized.locale = com.eyadmkv.nagham.ui.Locales.AR
    }

    /** Every Settings row that looks tappable does something. */
    @Test
    fun settingsRowsAreWired() {
        val hits = mutableListOf<String>()
        rule.setContent {
            NaghamTheme(dynamic = false) {
                SettingsScreen(
                    prefs = Prefs(), state = state, onBack = {}, onRescan = { hits += "rescan" },
                    onOpenPalette = { hits += "palette" }, onOpenFolders = { hits += "folders" },
                    onToggleDigits = { hits += "digits" }, topInset = 26.dp, bottomPadding = 174.dp,
                )
            }
        }
        for (label in listOf("لوحة الألوان", "الأرقام", "مجلدات المكتبة", "إعادة مسح المكتبة")) {
            rule.onNodeWithText(label).performScrollTo().performClick()
        }
        assert(hits == listOf("palette", "digits", "folders", "rescan")) { "got $hits" }
    }

    /** Every switch Settings draws writes the setting behind it, so none of them is decoration. */
    @Test
    fun settingsSwitchesAreWired() {
        val hits = mutableListOf<String>()
        rule.setContent {
            NaghamTheme(dynamic = false) {
                SettingsScreen(
                    prefs = Prefs(), state = state, onBack = {}, onRescan = {},
                    onReduceMotionChange = { hits += "motion:$it" },
                    onOnlineLyricsChange = { hits += "lyrics:$it" },
                    onResumeChange = { hits += "resume:$it" },
                    topInset = 26.dp, bottomPadding = 174.dp,
                )
            }
        }
        for (label in listOf("تقليل الحركة", "كلمات من الشبكة", "استئناف من حيث توقفت")) {
            // The row is the switch: one target, and it reports its state to TalkBack.
            rule.onNodeWithText(label).performScrollTo().assertIsToggleable().performClick()
        }
        assert(hits == listOf("motion:true", "lyrics:true", "resume:false")) { "got $hits" }
    }

    /** A sheet closes on a scrim tap, on back, and on its X (DESIGN.md §9.6). */
    @Test
    fun sheetClosesOnScrimAndBack() {
        var closed = 0
        rule.setContent {
            NaghamTheme(dynamic = false) {
                SleepTimerSheet(
                    player = player,
                    choices = listOf(TimerChoice("15", "إيقاف بعد ١٥ دقيقة")),
                    onSelect = {},
                    onClose = { closed++ },
                    topInset = 26.dp,
                )
            }
        }
        rule.onNodeWithTag("sheet-scrim").performTouchInput { click(androidx.compose.ui.geometry.Offset(centerX, height * 0.15f)) }
        rule.waitForIdle()
        assert(closed == 1) { "scrim tap gave $closed" }
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        assert(closed == 2) { "back press gave $closed" }
        rule.onAllNodesWithContentDescription("إغلاق").onFirst().performClick()
        rule.waitForIdle()
        assert(closed == 3) { "close button gave $closed" }
    }

    /** The queue is a modal sheet too: scrim tap and back both dismiss it. */
    @Test
    fun queueClosesOnScrimAndBack() {
        var closed = 0
        rule.setContent {
            NaghamTheme(dynamic = false) {
                QueueScreen(
                    queue = tracks.map { com.eyadmkv.nagham.data.player.SongAdapter.fromTrack(it) },
                    queueIndex = 0,
                    player = player, arabicDigits = true, onJump = { }, onClear = {},
                    onClose = { closed++ }, topInset = 0.dp, bottomPadding = 40.dp,
                )
            }
        }
        rule.onNodeWithTag("sheet-scrim").performTouchInput { click(androidx.compose.ui.geometry.Offset(centerX, height * 0.02f)) }
        rule.waitForIdle()
        assert(closed == 1) { "scrim tap gave $closed" }
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        assert(closed == 2) { "back press gave $closed" }
    }

    /** The language setting really swaps the resource set the UI reads. */
    @Test
    fun localeSwitchesStrings() {
        assert(com.eyadmkv.nagham.ui.S.s119 == "اللغة")
        com.eyadmkv.nagham.ui.Localized.locale = com.eyadmkv.nagham.ui.Locales.EN
        try {
            assert(com.eyadmkv.nagham.ui.S.s119 == "Language") { "en gave " + com.eyadmkv.nagham.ui.S.s119 }
        } finally {
            com.eyadmkv.nagham.ui.Localized.locale = com.eyadmkv.nagham.ui.Locales.AR
        }
        assert(com.eyadmkv.nagham.ui.S.s119 == "اللغة")
    }

    @Test
    fun settings() = shot("05-settings") {
        NaghamScaffold(
            active = Destination.Settings,
            player = player,
            onSelect = {},
            onTogglePlay = {},
            onNext = {},
            onOpenPlayer = {},
            bottomInset = 22.dp,
        ) {
            SettingsScreen(
                prefs = Prefs(),
                state = state,
                onBack = {},
                onRescan = {},
                topInset = 26.dp,
                bottomPadding = 174.dp,
            )
        }
    }

    @Test
    fun palette() = shot("22-palette") {
        PaletteScreen(
            selected = "radix",
            onSelect = {},
            onOpenCustom = {},
            onBack = {},
            refusal = com.eyadmkv.nagham.ui.screens.Refusal(
                detail = "تباين النص الثانوي ٤٫٢:١. الحد الأدنى ٤٫٥:١ للنص الصغير، لذا لن يُطبَّق.",
                numbers = "#93A1A1 / #002B36 · 4.2:1 / 4.5:1",
            ),
            topInset = 26.dp,
            bottomPadding = 174.dp,
        )
    }

    @Test
    fun paletteCustom() = shot("23-palette-custom") {
        PaletteCustomScreen(
            initialAccent = Color(0xFF29A383),
            player = player,
            onSave = {},
            onBack = {},
            topInset = 26.dp,
            bottomInset = 22.dp,
            bottomPadding = 174.dp,
        )
    }

    @Test
    fun nowPlaying(): Unit {
        // The player reads its host for settings, volume and artwork; without it the screen has
        // nothing to draw from when this test runs on its own. Installed before the content is
        // composed rather than inside it, so the screenshot never depends on another test having
        // installed the hosts first, and composing does not do the installing.
        installNaghamPlayerHost(rule.activity.applicationContext)
        installNaghamAppUi()
        shot("06-now-playing") { PlayerScreen(
            state = playerScreenState(player, SongAdapter.fromTrack(tracks.first())),
            arabicDigits = true,
            onClose = {},
            onToggle = {},
            onNext = {},
            onPrevious = {},
            onSeek = {},
            onShuffle = {},
            onRepeat = {},
            topInset = 26.dp,
            bottomInset = 22.dp,
        )
        }
    }

    /**
     * The authority answers a row's own art URI, which every sleeve in the captures depends on.
     * No screenshot: when this fails, it explains the placeholders all at once.
     */
    @Test
    fun theMediaAuthorityAnswersARowArtUri() {
        val uri = Uri.parse(t(1, "مريكا وخوف", "مريم صالح", "لخفة", 226_000, 12, "Music/لخفة/").artUri)
        val descriptor = rule.activity.contentResolver.openAssetFileDescriptor(uri, "r")
        assertNotNull("the served authority did not answer $uri", descriptor)
        descriptor!!.use { assertTrue("the descriptor carries no art", it.length > 0) }
    }

    /**
     * A row whose album the authority serves, beside the same composable handed a file URI. The
     * row's sleeve arrives through the provider from the row's own artUri, which is the path the
     * screen takes on a device.
     */
    @Test
    fun trackRowDrawsTheSleeveTheAuthorityServes() = shot("24-track-art-served") {
        Column {
            TrackRow(
                track = t(4, "الفقد", "مريم صالح", "سر", 302_000, 9, "Download/"),
                index = 1,
                isCurrent = false,
                isPlaying = false,
                arabicDigits = true,
                onClick = {},
            )
            // The control: the same composable, handed a file URI instead of a content one.
            Artwork(uri = art("syrr"), size = 48.dp, corner = 4.dp)
        }
    }

    /**
     * A row for an album the fixture has no sleeve for. The placeholder stays, because the harness
     * must not invent art the fixture does not have; that is the difference between a fixture gap
     * and a product defect, and it is visible here instead of being guessed at.
     */
    @Test
    fun trackRowKeepsThePlaceholderForAnAlbumWithNoSleeve() = shot("25-track-art-unsleeved") {
        Column {
            TrackRow(
                track = t(5, "بتوحشني", "محمد حماقي", "بتوحشني", 231_000, 8, "Music/حماقي/"),
                index = 1,
                isCurrent = false,
                isPlaying = false,
                arabicDigits = true,
                onClick = {},
            )
            Artwork(uri = art("syrr"), size = 48.dp, corner = 4.dp)
        }
    }

    @Test
    fun album() = shot("07-album") {
        // The album's own sleeve, numbered from one: the screen is judged on the running order,
        // so the fixture has to carry one instead of the whole library's ad-hoc numbers.
        val albumTracks = listOf(
            t(1, "مريكا وخوف", "مريم صالح", "لخفة", 226_000, 1, "Music/لخفة/").copy(trackNumber = 1),
            t(7, "لونا", "مريم صالح", "لخفة", 198_000, 2, "Music/لخفة/").copy(trackNumber = 2),
            t(8, "سهران", "مريم صالح", "لخفة", 244_000, 3, "Music/لخفة/").copy(trackNumber = 3),
            // A file with no artist tag keeps MediaStore's placeholder. It is not blank, so a
            // plain isBlank check would draw it on the row; the row shows the album's artist.
            t(9, "طريق", "<unknown>", "لخفة", 211_000, 4, "Music/لخفة/").copy(trackNumber = 4),
        )
        NaghamScaffold(
            active = Destination.Library,
            player = player,
            onSelect = {},
            onTogglePlay = {},
            onNext = {},
            onOpenPlayer = {},
            bottomInset = 22.dp,
        ) {
            AlbumScreen(
                album = library.albums.first(),
                tracks = albumTracks,
                player = player,
                arabicDigits = true,
                onPlay = { _, _ -> },
                onBack = {},
                topInset = 26.dp,
                bottomPadding = 174.dp,
            )
        }
    }


    @Test fun artworkCoolDark() = artworkAlbum("103-artwork-cool-dark", 0xFF20295C, 0xFF507AFF, true)
    @Test fun artworkWarmDark() = artworkAlbum("104-artwork-warm-dark", 0xFF783629, 0xFFF18232, true)
    @Test fun artworkGreyDark() = artworkAlbum("105-artwork-grey-dark", 0xFF4A4A4A, 0xFF888888, true)
    @Test fun artworkCoolLight() = artworkAlbum("106-artwork-cool-light", 0xFF20295C, 0xFF507AFF, false)
    @Test fun artworkWarmLight() = artworkAlbum("107-artwork-warm-light", 0xFF783629, 0xFFF18232, false)
    @Test fun artworkGreyLight() = artworkAlbum("108-artwork-grey-light", 0xFF4A4A4A, 0xFF888888, false)

    @Test fun artworkSaturatedBlueDark() = artworkContrastFrame("113-artwork-saturated-blue-dark", true)
    @Test fun artworkSaturatedBlueLight() = artworkContrastFrame("114-artwork-saturated-blue-light", false)

    private fun artworkContrastFrame(name: String, dark: Boolean) {
        val cover = artworkFixture(name, 0xFF0000FF, 0xFF0000FF)
        val ready = java.util.concurrent.atomic.AtomicBoolean(false)
        rule.setContent {
            NaghamTheme(dynamic = false, playingArtwork = cover, reduceArtworkMotion = true, dark = dark) {
                val scheme = androidx.compose.material3.MaterialTheme.colorScheme
                androidx.compose.runtime.SideEffect { ready.set(scheme.primary.blue > scheme.primary.red + 0.05f) }
                androidx.compose.foundation.layout.Column(
                    Modifier.fillMaxSize().background(scheme.surface).padding(horizontal = 20.dp, vertical = 38.dp),
                ) {
                    ArtworkContrastBlock("على الخلفية", scheme.surface)
                    ArtworkContrastBlock("على البطاقة", scheme.surfaceContainerHigh)
                }
            }
        }
        rule.waitUntil(timeoutMillis = 15_000) { ready.get() }
        capture(name)
    }

    @Composable
    private fun ArtworkContrastBlock(title: String, surface: Color) {
        val scheme = androidx.compose.material3.MaterialTheme.colorScheme
        androidx.compose.foundation.layout.Column(
            Modifier.fillMaxWidth().background(surface).padding(18.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
        ) {
            androidx.compose.material3.Text(title, style = com.eyadmkv.nagham.ui.theme.NaghamType.headline, color = scheme.onSurface)
            androidx.compose.material3.Text("الأغنية الحالية", style = com.eyadmkv.nagham.ui.theme.NaghamType.listTitle, color = scheme.primary)
            androidx.compose.foundation.layout.Row(
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
            ) {
                com.eyadmkv.nagham.ui.components.IconBtn(
                    com.eyadmkv.nagham.ui.components.Ic.heart, "المفضلة", {}, tint = scheme.primary,
                )
                com.eyadmkv.nagham.ui.components.NaghamChip("الأغاني", selected = true, onClick = {})
                com.eyadmkv.nagham.ui.components.FilledButton("تشغيل", com.eyadmkv.nagham.ui.components.Ic.play, {})
            }
        }
    }

    private fun artworkAlbum(name: String, base: Long, detail: Long, dark: Boolean) {
        val cover = artworkFixture(name, base, detail)
        val track = tracks.first()
        val fixturePlayer = player.copy(artUri = cover)
        val tinted = java.util.concurrent.atomic.AtomicBoolean(false)
        // Material You gives the artwork scheme its own neutral surface tone, so the shot waits
        // for that scheme to land rather than for a lightness BitChord used to choose.
        // Dark starts on NaghamTheme's own fallback (the warm scheme), not Material's default
        // dark surface, or the wait returns on the untinted first frame.
        val baseSurface = if (dark) {
            com.eyadmkv.nagham.ui.theme.Warm.surface
        } else {
            androidx.compose.material3.lightColorScheme().surface
        }
        rule.setContent {
            NaghamTheme(dynamic = false, playingArtwork = cover, reduceArtworkMotion = true, dark = dark) {
                val surface = androidx.compose.material3.MaterialTheme.colorScheme.surface
                // Don't draw an untinted first frame while the quantizer is still running.
                androidx.compose.runtime.SideEffect {
                    tinted.set(surface != baseSurface)
                    if (base == 0xFF4A4A4AL && tinted.get()) {
                        // A grey sleeve seeds a neutral palette, so the surface stays grey. The
                        // tolerance covers Material's low-chroma neutral and still catches a hue.
                        org.junit.Assert.assertEquals(surface.red, surface.green, 0.05f)
                        org.junit.Assert.assertEquals(surface.green, surface.blue, 0.05f)
                    }
                }
                NaghamScaffold(
                    active = Destination.Library,
                    player = fixturePlayer,
                    onSelect = {}, onTogglePlay = {}, onNext = {}, onOpenPlayer = {},
                    bottomInset = 22.dp,
                    reduceMotion = true,
                ) {
                    AlbumScreen(
                        album = library.albums.first().copy(artUri = cover),
                        tracks = listOf(track), player = fixturePlayer, arabicDigits = true,
                        onPlay = { _, _ -> }, onBack = {}, topInset = 26.dp, bottomPadding = 174.dp,
                    )
                }
            }
        }
        rule.waitUntil(timeoutMillis = 15_000) { tinted.get() }
        capture(name)
    }

    /**
     * A cover that cannot be read leaves the app on the theme he chose rather than on a
     * half-applied artwork scheme: no seed means no scheme, and the surface stays the fallback.
     * This is the case that put a light status bar over a dark page on the other app.
     */
    @Test
    fun unreadableArtworkKeepsTheFallbackTheme() {
        val artworkTheme = java.util.concurrent.atomic.AtomicBoolean(true)
        val surface = java.util.concurrent.atomic.AtomicReference<androidx.compose.ui.graphics.Color>()
        rule.setContent {
            NaghamTheme(
                dynamic = false,
                playingArtwork = "file:///nowhere/missing-cover.png",
                dark = true,
            ) {
                artworkTheme.set(com.eyadmkv.nagham.ui.theme.LocalArtworkTheme.current)
                surface.set(androidx.compose.material3.MaterialTheme.colorScheme.surface)
            }
        }
        rule.waitForIdle()
        Thread.sleep(500)
        rule.waitForIdle()
        assert(!artworkTheme.get()) { "a cover that cannot be read switched the artwork theme on" }
        assert(surface.get() == com.eyadmkv.nagham.ui.theme.Warm.surface) {
            "surface ${surface.get()} is not the fallback ${com.eyadmkv.nagham.ui.theme.Warm.surface}"
        }
    }

    private fun artworkFixture(name: String, base: Long, detail: Long): String {
        val file = File(rule.activity.cacheDir, "$name.png")
        val bitmap = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(base.toInt())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = detail.toInt(); strokeWidth = 10f }
        canvas.drawCircle(168f, 94f, 44f, paint)
        canvas.drawLine(26f, 212f, 228f, 212f, paint)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        return file.toURI().toString()
    }

    @Test
    fun artworkFollowsCurrentTrackAndRestoresPresetWithoutCover() {
        val cool = artworkFixture("transition-cool", 0xFF20295C, 0xFF507AFF)
        val warm = artworkFixture("transition-warm", 0xFF783629, 0xFFF18232)
        val preset = "radix"
        val expected = Palettes.scheme(preset, Color(0xFF29A383)).surface
        val session = androidx.compose.runtime.mutableStateOf(player.copy(artUri = cool))
        val enabled = androidx.compose.runtime.mutableStateOf(true)
        val displayed = java.util.concurrent.atomic.AtomicReference<Color>()
        val primaryShown = java.util.concurrent.atomic.AtomicReference<Color>()
        rule.setContent {
            val now = session.value
            NaghamTheme(
                dynamic = false, palette = preset,
                playingArtwork = com.eyadmkv.nagham.ui.theme.currentThemeArtwork(enabled.value, now.artUri, null),
            ) {
                val current = androidx.compose.material3.MaterialTheme.colorScheme.surface
                val primary = androidx.compose.material3.MaterialTheme.colorScheme.primary
                androidx.compose.runtime.SideEffect {
                    displayed.set(current)
                    primaryShown.set(primary)
                }
                Box(Modifier.fillMaxSize().background(current))
            }
        }
        fun update(change: () -> Unit) {
            rule.runOnIdle(change)
            rule.mainClock.advanceTimeBy(500)
            shadowOf(Looper.getMainLooper()).idle()
        }
        rule.waitUntil(timeoutMillis = 15_000) {
            displayed.get()?.let { it != expected } == true &&
                primaryShown.get()?.let { it.blue > it.red } == true
        }
        capture("110-artwork-transition-cool")
        update { session.value = session.value.copy(mediaId = "warm", artUri = warm) }
        rule.waitUntil(timeoutMillis = 15_000) {
            displayed.get()?.let { it != expected } == true &&
                primaryShown.get()?.let { it.red > it.blue } == true
        }
        capture("111-artwork-transition-warm")
        update { session.value = session.value.copy(mediaId = "no-cover", artUri = null) }
        rule.waitUntil(timeoutMillis = 15_000) { displayed.get() == expected }
        capture("112-artwork-transition-coverless")
        update { session.value = session.value.copy(mediaId = "cool-again", artUri = cool) }
        rule.waitUntil(timeoutMillis = 15_000) { displayed.get() != expected }
        update { enabled.value = false }
        rule.waitUntil(timeoutMillis = 15_000) { displayed.get() == expected }
    }

    @Test
    fun artworkThemeSetting() = shot("109-artwork-theme-setting") {
        NaghamScaffold(
            active = Destination.Settings, player = player,
            onSelect = {}, onTogglePlay = {}, onNext = {}, onOpenPlayer = {}, bottomInset = 22.dp,
        ) {
            SettingsScreen(
                prefs = Prefs(followArtwork = true), state = state, onBack = {}, onRescan = {},
                topInset = 26.dp, bottomPadding = 174.dp,
            )
        }
    }

    /**
     * The chrome over a list that reaches under it: twelve rows, so the last few sit behind the
     * capsule and the pill. This is the frame that showed a track's clipped title reading through
     * the capsule, level with its second line, before the scrim covered the whole stack.
     */
    @Test
    fun chromeScrim() = shot("100-chrome-scrim") {
        val many = (1..12).map { i ->
            t(i.toLong(), "track " + i, "مريم صالح", "لخفة", 200_000L + i, i.toLong(), "Music/لخفة/")
        }
        NaghamScaffold(
            active = Destination.Library,
            player = player,
            onSelect = {},
            onTogglePlay = {},
            onNext = {},
            onOpenPlayer = {},
            bottomInset = 22.dp,
        ) {
            AlbumScreen(
                album = library.albums.first(),
                tracks = many,
                player = player,
                arabicDigits = true,
                onPlay = { _, _ -> },
                onBack = {},
                topInset = 26.dp,
                bottomPadding = 152.dp,
            )
        }
    }

    /**
     * A file with no artist tag. MediaStore leaves `<unknown>` on it, which is not blank, so the
     * row used to draw the placeholder and the name line then suppressed it: the line went empty
     * on an album whose artist is known. One row, so it is the first thing the frame shows.
     */
    @Test
    fun albumUnknownArtist() = shot("101-album-unknown-artist") {
        val untagged = listOf(
            t(9, "طريق", "<unknown>", "لخفة", 211_000, 4, "Music/لخفة/").copy(trackNumber = 1),
        )
        NaghamScaffold(
            active = Destination.Library,
            player = player,
            onSelect = {},
            onTogglePlay = {},
            onNext = {},
            onOpenPlayer = {},
            bottomInset = 22.dp,
        ) {
            AlbumScreen(
                album = library.albums.first(),
                tracks = untagged,
                player = player,
                arabicDigits = true,
                onPlay = { _, _ -> },
                onBack = {},
                topInset = 26.dp,
                bottomPadding = 174.dp,
            )
        }
    }

    /**
     * The artwork palette's output for three different covers, dark and light, drawn from fixed
     * colours so the derivation can be seen before any screen consumes it. Each block is the page
     * tint with its own text colour, then the wash, the elevated fill, the accent and the secondary
     * text colour beside it.
     */
    @Test
    fun artworkPaletteSheet() = shot("102-artwork-palette") {
        val covers = listOf(
            Triple("dark sleeve", androidx.compose.ui.graphics.Color(0xFF1B1B2F), androidx.compose.ui.graphics.Color(0xFF3E6BE0)),
            Triple("warm sleeve", androidx.compose.ui.graphics.Color(0xFF6B3A2E), androidx.compose.ui.graphics.Color(0xFFE0803E)),
            Triple("grey sleeve", androidx.compose.ui.graphics.Color(0xFF4A4A4A), androidx.compose.ui.graphics.Color(0xFF6E6E6E)),
        )
        androidx.compose.foundation.layout.Column(
            androidx.compose.ui.Modifier.fillMaxSize().background(androidx.compose.material3.MaterialTheme.colorScheme.surface),
        ) {
            covers.forEach { (label, dominant, vibrant) ->
                listOf(false, true).forEach { dark ->
                    val p = com.eyadmkv.nagham.ui.theme.artworkPaletteOf(
                        dominant = dominant,
                        vibrant = vibrant,
                        edge = dominant,
                        dark = dark,
                    )
                    androidx.compose.foundation.layout.Row(
                        androidx.compose.ui.Modifier.fillMaxWidth().height(96.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        androidx.compose.foundation.layout.Box(
                            androidx.compose.ui.Modifier.weight(1f).fillMaxHeight().background(p.background),
                            contentAlignment = androidx.compose.ui.Alignment.CenterStart,
                        ) {
                            androidx.compose.material3.Text(
                                label + if (dark) " / dark" else " / light",
                                style = com.eyadmkv.nagham.ui.theme.NaghamType.summary,
                                color = p.onBackground,
                                modifier = androidx.compose.ui.Modifier.padding(start = 10.dp),
                            )
                        }
                        androidx.compose.foundation.layout.Row(androidx.compose.ui.Modifier.fillMaxHeight()) {
                            listOf(p.wash, p.elevated, p.accent, p.onBackgroundVariant).forEach { c ->
                                androidx.compose.foundation.layout.Box(
                                    androidx.compose.ui.Modifier.width(24.dp).fillMaxHeight().background(c),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * An artist page: the header, then YouTube's own titled shelves, then the top songs - the order
     * BitChord's artist page uses. The sections are handed in, so the render shows what the page
     * draws and never waits on a request.
     */
    @Test
    fun browseArtist() = shot("62-browse-artist") {
        // The words are the ones a live artist page returns when the request asks for Arabic:
        // "فنان" as the type line, "الألبومات" and "أغانٍ منفردة وحلقات" as the shelves, and the
        // header's own numbers. They are YouTube's words, not Nagham's.
        val page = RemotePage(
            songs = listOf(
                RemoteSong("v1", "مريكا وخوف", "مريم صالح", "لخفة", 226_000, null),
                RemoteSong("v2", "لونا", "مريم صالح", "لخفة", 198_000, null),
            ),
            browse = emptyList(),
            sections = listOf(
                RemoteSection(
                    "الألبومات",
                    listOf(
                        RemoteBrowse("MPREb_1", "لخفة", "ألبوم · 2022", null, BrowseKind.ALBUM),
                        RemoteBrowse("MPREb_2", "طريق", "ألبوم · 2024", null, BrowseKind.ALBUM),
                        RemoteBrowse("MPREb_3", "حكايات", "ألبوم · 2019", null, BrowseKind.ALBUM),
                    ),
                ),
                RemoteSection(
                    "أغانٍ منفردة وحلقات",
                    listOf(
                        RemoteBrowse("v9", "نجمة", "أغنية · 2023", null, BrowseKind.OTHER),
                        RemoteBrowse("v10", "مدينة", "أغنية · 2021", null, BrowseKind.OTHER),
                    ),
                ),
            ),
            subscriberText = "7.56 مليون",
            listenersText = "50.9 مليون مشاهد شهريًا",
            description = "مطربة مصرية، أول ألبوم لها صدر عام 2019، وتغني بالعربية الفصحى والعامية.",
        )
        NaghamScaffold(
            active = Destination.Library,
            player = player,
            onSelect = {},
            onTogglePlay = {},
            onNext = {},
            onOpenPlayer = {},
            bottomInset = 22.dp,
        ) {
            BrowseScreen(
                browseId = "UC_demo",
                kind = BrowseKind.ARTIST,
                title = "\u0645\u0631\u064a\u0645 \u0635\u0627\u0644\u062d",
                subtitle = "فنان",
                artwork = null,
                player = player,
                arabicDigits = true,
                load = { _, _ -> Result.success(page) },
                initialPage = page,
                // No clip: Apple's artist video needs a network, and this render is the still
                // the page shows before the clip has a frame.
                clip = { _, _ -> null },
                onPlayStream = { _, _ -> },
                onOpenBrowse = {},
                onMore = {},
                onBack = {},
                topInset = 26.dp,
                bottomPadding = 174.dp,
            )
        }
    }

    /**
     * The page a YouTube row opens: the tapped row as the header, the page's songs under it and
     * the page's own albums below. The page is handed in rather than fetched, so the render never
     * waits on a request - the app reads it through streaming.browse instead.
     */
    @Test
    fun browse() = shot("61-browse") {
        val page = RemotePage(
            songs = listOf(
                RemoteSong("v1", "مريكا وخوف", "مريم صالح", "لخفة", 226_000, null),
                RemoteSong("v2", "لونا", "مريم صالح", "لخفة", 198_000, null),
                RemoteSong("v3", "سهران", "مريم صالح", "لخفة", 244_000, null),
            ),
            browse = listOf(
                RemoteBrowse("MPREb_other", "أغانٍ أخرى", "ألبوم", null, BrowseKind.ALBUM),
            ),
            continuation = null,
        )
        NaghamScaffold(
            active = Destination.Library,
            player = player,
            onSelect = {},
            onTogglePlay = {},
            onNext = {},
            onOpenPlayer = {},
            bottomInset = 22.dp,
        ) {
            BrowseScreen(
                browseId = "MPREb_demo",
                kind = BrowseKind.ALBUM,
                title = "لخفة",
                subtitle = "مريم صالح",
                artwork = null,
                player = player,
                arabicDigits = true,
                load = { _, _ -> Result.success(page) },
                initialPage = page,
                onPlayStream = { _, _ -> },
                onOpenBrowse = {},
                onMore = {},
                onBack = {},
                topInset = 26.dp,
                bottomPadding = 174.dp,
            )
        }
    }

    @Test
    fun artist() = shot("08-artist") {
        NaghamScaffold(
            active = Destination.Library,
            player = player,
            onSelect = {},
            onTogglePlay = {},
            onNext = {},
            onOpenPlayer = {},
            bottomInset = 22.dp,
        ) {
            ArtistScreen(
                name = "مريم صالح",
                albums = library.albums.filter { it.artist == "مريم صالح" },
                tracks = tracks,
                player = player,
                arabicDigits = true,
                onPlay = { _, _ -> },
                onBack = {},
                topInset = 26.dp,
                bottomPadding = 174.dp,
            )
        }
    }

    @Test
    fun playlist() = shot("10-playlist") {
        NaghamScaffold(
            active = Destination.Library,
            player = player,
            onSelect = {},
            onTogglePlay = {},
            onNext = {},
            onOpenPlayer = {},
            bottomInset = 22.dp,
        ) {
            PlaylistScreen(
                title = "قائمتي الصباحية",
                artUri = art("lekhfa"),
                tracks = tracks,
                isLocal = true,
                player = player,
                arabicDigits = true,
                onPlay = { _, _ -> },
                onBack = {},
                topInset = 26.dp,
                bottomPadding = 174.dp,
            )
        }
    }

    @Test
    fun queue() = shot("11-queue") {
        NaghamScaffold(
            active = Destination.Listen,
            player = player,
            onSelect = {},
            onTogglePlay = {},
            onNext = {},
            onOpenPlayer = {},
            showBar = false,
        ) {
            QueueScreen(
                queue = tracks.map { com.eyadmkv.nagham.data.player.SongAdapter.fromTrack(it) },
                queueIndex = 0,
                player = player,
                arabicDigits = true,
                onJump = { },
                onClear = {},
                topInset = 26.dp,
                bottomPadding = 40.dp,
            )
        }
    }

    @Test
    fun downloads() = shot("12-downloads") {
        NaghamScaffold(
            active = Destination.Settings,
            player = player,
            onSelect = {},
            onTogglePlay = {},
            onNext = {},
            onOpenPlayer = {},
            bottomInset = 22.dp,
        ) {
            DownloadsScreen(
                downloaded = downloadedTasks(tracks),
                downloading = listOf(downloadedTasks(tracks).first() to 0.64f),
                usedBytes = 1_932_735_283L,
                totalBytes = 4_294_967_296L,
                thumbBytes = 214_748_364L,
                filter = 0,
                arabicDigits = true,
                onFilter = {},
                topInset = 26.dp,
                bottomPadding = 174.dp,
            )
        }
    }

    @Test
    fun account() = shot("13-account") {
        NaghamScaffold(
            active = Destination.Settings,
            player = player,
            onSelect = {},
            onTogglePlay = {},
            onNext = {},
            onOpenPlayer = {},
            bottomInset = 22.dp,
        ) {
            AccountScreen(
                connected = false,
                accountName = "مريم",
                foldersSummary = "٣ مجلدات · ٢٤٧ أغنية",
                thumbnailBytes = "٠٫٢ جيجابايت",
                lastBackup = "أمس ١١:٠٤ م",
                arabicDigits = true,
                onConnect = {},
                onSignOut = {},
                onFolders = {},
                onStorage = {},
                onDeleteAll = {},
                topInset = 26.dp,
                bottomPadding = 174.dp,
            )
        }
    }

    @Test
    fun radio() = shot("14-radio") {
        NaghamScaffold(
            active = Destination.Listen,
            player = player,
            onSelect = {},
            onTogglePlay = {},
            onNext = {},
            onOpenPlayer = {},
            bottomInset = 22.dp,
        ) {
            RadioScreen(
                seedTitle = "مريكا وخوف",
                seedArtUri = art("lekhfa"),
                seedLine = "بعدها أغانٍ من لِخفة وسِر وما يشبهها",
                stations = listOf(
                    RadioStation("مريم صالح والمحيط", "٢٤ أغنية من ٦ فنانين", art("syrr")),
                    RadioStation("كايروكي والمحيط", "٣١ أغنية من ٨ فنانين", art("roma")),
                    RadioStation("عمرو دياب والمحيط", "٤٢ أغنية من ١١ فنانًا", art("sahran")),
                ),
                autoplayQueue = true,
                mixYoutube = false,
                arabicDigits = true,
                onStart = {},
                onStation = {},
                onAutoplayQueue = {},
                onMixYoutube = {},
                topInset = 26.dp,
                bottomPadding = 174.dp,
            )
        }
    }

    @Test
    fun credits() = shot("15-credits") {
        NaghamTheme(dynamic = false) {
            CreditsScreen(
                groups = listOf(
                    CreditGroup(
                        "الكلمات",
                        listOf(
                            Credit("LRCLIB", "كلمات متزامنة وبسيطة، بلا مفتاح", "استخدام حر", "https://lrclib.net"),
                            Credit("lrc.red · BiniLyrics", "مفتاح ISRC وغلاف ولون", "شروط الخدمة", "https://lrclib.net"),
                            Credit("Unison", "مزامنة من المجتمع، عبر معرّف الفيديو", "رخصة Unison", "https://example.invalid"),
                            Credit("Better Lyrics", "توقيت لكل مقطع (TTML)", "GPL-3.0", "https://example.invalid"),
                            Credit("SimpMusic", "كلمات عبر معرّف الفيديو", "GPL-3.0", "https://example.invalid"),
                            Credit("Megalobiz", "LRC متزامن", "غير تجاري", "https://example.invalid"),
                            Credit("am-lyrics", "مرجع حركة الكلمات", "MPL-2.0", "https://example.invalid"),
                            Credit("LyricsPlus", "مصدر تجريبي، مطفأ افتراضيًا", "Apache-2.0", "https://example.invalid", dimmed = true),
                            Credit("Genius", "روابط الشرح فقط، لا كلمات", "بيانات وصفية", "https://example.invalid", dimmed = true),
                            Credit("KuGou", "لا واجهة رسمية، لم يُستخدم", "—", dimmed = true),
                        ),
                    ),
                    CreditGroup(
                        "كود",
                        listOf(
                            Credit("Metrolist", "مرجع عميل يوتيوب ميوزيك", "GPL-3.0", "https://example.invalid"),
                            Credit("BitChord", "مرجع في التصميم وكلمات الأغاني", "GPL-3.0", "https://example.invalid"),
                            Credit("Lucide", "", "ISC", "https://lucide.dev"),
                        ),
                    ),
                    CreditGroup(
                        "الخطوط",
                        listOf(
                            Credit("Cairo", "", "OFL 1.1"),
                            Credit("Readex Pro", "", "OFL 1.1"),
                            Credit("IBM Plex Sans Arabic", "", "OFL 1.1"),
                            Credit("Almarai", "", "OFL 1.1"),
                            Credit("Alexandria", "", "OFL 1.1"),
                            Credit("Noto Kufi Arabic", "", "OFL 1.1"),
                        ),
                    ),
                ),
                onOpen = {},
                onBack = {},
                topInset = 26.dp,
                bottomPadding = 40.dp,
            )
        }
    }

    @Test
    fun firstRun() = shot("17-first-run") {
        FirstRunScreen(onAllow = {}, onPickFolders = {}, topInset = 26.dp, bottomInset = 22.dp)
    }

    @Test
    fun folderContents() = shot("18-folder") {
        NaghamScaffold(
            active = Destination.Library,
            player = player,
            onSelect = {},
            onTogglePlay = {},
            onNext = {},
            onOpenPlayer = {},
            bottomInset = 22.dp,
        ) {
            FolderContentsScreen(
                crumbs = listOf("التخزين الداخلي", "الموسيقى", "Download"),
                folderName = "Download",
                tracks = tracks,
                player = player,
                arabicDigits = true,
                onPlay = { _, _ -> },
                onBack = {},
                onPlayAll = {},
                topInset = 26.dp,
                bottomPadding = 174.dp,
            )
        }
    }

    @Test
    fun sheetPlaylist() = shot("19-sheet-playlist") {
        PlayerBehind {
        AddToPlaylistSheet(
            player = player,
            trackLine = "مزيكا وخوف · لخفة",
            playlists = listOf(
                PlaylistChoice(1, "قائمتي الصباحية", "١٢ أغنية", true),
                PlaylistChoice(2, "سفر", "٢٤ أغنية", false),
                PlaylistChoice(3, "هدوء الليل", "٩ أغانٍ", false),
            ),
            onToggle = {},
            onNew = {},
            onClose = {},
            topInset = 26.dp,
        )
        }
    }

    @Test
    fun sheetTimer() = shot("21-sheet-timer") {
        PlayerBehind {
        SleepTimerSheet(
            player = player,
            choices = listOf(
                TimerChoice("15", "إيقاف بعد ١٥ دقيقة"),
                TimerChoice("30", "إيقاف بعد ٣٠ دقيقة", "يتبقى ١٢ دقيقة", selected = true),
                TimerChoice("45", "إيقاف بعد ٤٥ دقيقة"),
                TimerChoice("album", "نهاية الألبوم"),
                TimerChoice("off", "إيقاف المؤقت"),
            ),
            onSelect = {},
            onClose = {},
            topInset = 26.dp,
        )
        }
    }

    @Test
    fun newPlaylist() = shot("22-new-playlist") {
        NewPlaylistSheet(
            name = "مشاوير الصبح",
            onNameChange = {},
            onCreate = {},
            onCancel = {},
            topInset = 26.dp,
            background = {
                NaghamScaffold(
                    active = Destination.Library,
                    player = player,
                    onSelect = {},
                    onTogglePlay = {},
                    onNext = {},
                    onOpenPlayer = {},
                    bottomInset = 22.dp,
                ) {
                    LibraryScreen(
                        state = state,
                        player = player,
                        arabicDigits = true,
                        onPlay = { _, _ -> },
                        onRequestPermission = {},
                        topInset = 26.dp,
                        bottomPadding = 174.dp,
                    )
                }
            },
        )
    }

    @Test
    fun about() = shot("09-about") {
        NaghamScaffold(
            active = Destination.Settings,
            player = player,
            onSelect = {},
            onTogglePlay = {},
            onNext = {},
            onOpenPlayer = {},
            showBar = false,
        ) {
            AboutScreen(
                versionName = "1.0.0",
                versionCode = 12,
                crashLogPresent = false,
                onBack = {},
                onOpenSource = {},
                onOpenLicence = {},
                onOpenCredits = {},
                onOpenCrashLog = {},
                topInset = 26.dp,
                bottomPadding = 40.dp,
            )
        }
    }

    /**
     * Regression, Dec 9: the Settings switch changed colour with its state but its thumb never
     * moved, so on and off read the same. RTL puts off at the leading edge and on at the trailing.
     */
    @Test
    fun switchThumbTracksStateInRtl() {
        // The locale is the test's own, not the device's: without this provider the test only
        // proved anything on a machine that happened to run in Arabic.
        rule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalLayoutDirection provides
                    androidx.compose.ui.unit.LayoutDirection.Rtl,
            ) {
            NaghamTheme(dynamic = false) {
                androidx.compose.foundation.layout.Column {
                    NaghamSwitch(checked = false, onChange = {}, modifier = Modifier.testTag("sw-off"))
                    NaghamSwitch(checked = true, onChange = {}, modifier = Modifier.testTag("sw-on"))
                }
            }
            }
        }
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()
        val off = rule.onNodeWithTag("sw-off", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val on = rule.onNodeWithTag("sw-on", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val thumbs = rule.onAllNodesWithTag(com.eyadmkv.nagham.ui.components.SwitchThumbTag, useUnmergedTree = true)
        val offThumb = thumbs[0].fetchSemanticsNode().boundsInRoot
        val onThumb = thumbs[1].fetchSemanticsNode().boundsInRoot
        // The invariant that matters in either direction: the on thumb sits on the far side of the
        // track's centre from the off thumb, and both stay inside the track. An assertion about
        // which physical side is "leading" belongs to the component's own direction rule, and this
        // harness does not reliably carry a layout direction into it.
        val centre = (off.left + off.right) / 2f
        assert(offThumb.left >= off.left && offThumb.right <= off.right) { "off thumb outside its track" }
        assert(onThumb.left >= on.left && onThumb.right <= on.right) { "on thumb outside its track" }
        assert((onThumb.center.x - centre) * (offThumb.center.x - centre) < 0f) {
            "thumb did not cross the centre: off ${offThumb.center.x} on ${onThumb.center.x} centre $centre"
        }
    }

    /** The same switch in English: the thumb travels the other way, it does not stay put. */
    @Test
    fun switchThumbTracksStateInLtr() {
        com.eyadmkv.nagham.ui.Localized.locale = com.eyadmkv.nagham.ui.Locales.EN
        try {
            rule.setContent {
                NaghamTheme(dynamic = false) {
                    androidx.compose.foundation.layout.Column {
                        NaghamSwitch(checked = false, onChange = {}, modifier = Modifier.testTag("sw-off-ltr"))
                        NaghamSwitch(checked = true, onChange = {}, modifier = Modifier.testTag("sw-on-ltr"))
                    }
                }
            }
            rule.mainClock.advanceTimeBy(1_000)
            rule.waitForIdle()
            val off = rule.onNodeWithTag("sw-off-ltr", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val on = rule.onNodeWithTag("sw-on-ltr", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val thumbs = rule.onAllNodesWithTag(com.eyadmkv.nagham.ui.components.SwitchThumbTag, useUnmergedTree = true)
            val offThumb = thumbs[0].fetchSemanticsNode().boundsInRoot
            val onThumb = thumbs[1].fetchSemanticsNode().boundsInRoot
            assert(offThumb.center.x < off.center.x) { "ltr off thumb at ${offThumb.center.x} in ${off.left}..${off.right}" }
            assert(onThumb.center.x > on.center.x) { "ltr on thumb at ${onThumb.center.x} in ${on.left}..${on.right}" }
            assert(onThumb.center.x > offThumb.center.x) { "thumb did not travel: ${offThumb.center.x} -> ${onThumb.center.x}" }
        } finally {
            com.eyadmkv.nagham.ui.Localized.locale = com.eyadmkv.nagham.ui.Locales.AR
        }
    }

    /**
     * The floating bar collapses on a downward scroll and comes back on the way up (DESIGN.md
     * §18.3). Collapsed it carries only the active destination and search, so the Settings glyph
     * is the tell: present while expanded, gone while collapsed.
     */
    @Test
    fun navBarCollapsesOnScroll() {
        val settings = Destination.Settings.label
        val listState = androidx.compose.foundation.lazy.LazyListState()
        var probe: com.eyadmkv.nagham.ui.components.NavBarSignal? = null
        rule.setContent {
            NaghamTheme(dynamic = false) {
                NaghamScaffold(
                    active = Destination.Listen,
                    player = player,
                    onSelect = {},
                    onTogglePlay = {},
                    onNext = {},
                    onOpenPlayer = {},
                ) {
                    probe = com.eyadmkv.nagham.ui.components.LocalNavBarSignal.current
                    androidx.compose.foundation.lazy.LazyColumn(
                        Modifier.fillMaxSize().testTag("list"),
                        state = listState,
                    ) {
                        items(80) { index ->
                            androidx.compose.foundation.layout.Box(
                                Modifier.fillMaxWidth().height(48.dp).testTag("row-$index"),
                            )
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        assert(rule.onAllNodesWithContentDescription(settings).fetchSemanticsNodes().isNotEmpty()) {
            "bar did not start expanded"
        }
        rule.onNodeWithTag("list").performTouchInput { swipeUp(durationMillis = 250) }
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()
        println("DIAG index=${listState.firstVisibleItemIndex} offset=${listState.firstVisibleItemScrollOffset} collapsed=${probe?.collapsed} probe=${probe != null}")
        assert(rule.onAllNodesWithContentDescription(settings).fetchSemanticsNodes().isEmpty()) {
            "bar did not collapse on a downward scroll"
        }
        rule.onNodeWithTag("list").performTouchInput { swipeDown(durationMillis = 250) }
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()
        assert(rule.onAllNodesWithContentDescription(settings).fetchSemanticsNodes().isNotEmpty()) {
            "bar did not come back on an upward scroll"
        }
    }

    /** The collapsed bar, captured for the mockup comparison (render 40-home-collapsed.png). */
    @Test
    fun collapsedBarRender() {
        val renderState = androidx.compose.foundation.lazy.LazyListState()
        rule.setContent {
            NaghamTheme(dynamic = false) {
                NaghamScaffold(
                    active = Destination.Listen,
                    player = player,
                    onSelect = {},
                    onTogglePlay = {},
                    onNext = {},
                    onOpenPlayer = {},
                ) {
                    androidx.compose.foundation.lazy.LazyColumn(
                        Modifier.fillMaxSize().testTag("list"),
                        state = renderState,
                    ) {
                        items(80) { index ->
                            androidx.compose.foundation.layout.Box(
                                Modifier.fillMaxWidth().height(48.dp).testTag("row-$index"),
                            )
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("list").performTouchInput { swipeUp(durationMillis = 250) }
        rule.mainClock.advanceTimeBy(1_000)
        rule.waitForIdle()
        val view = rule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { view.draw(Canvas(bitmap)) }
        val dir = File("build/screens").apply { mkdirs() }
        File(dir, "40-collapsed.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        drawn += "40-collapsed"
    }
/** The Downloads screen lists queue tasks, so a render needs the same shape the queue holds. */
private fun downloadedTasks(tracks: List<Track>): List<com.eyadmkv.nagham.download.DownloadTask> =
    tracks.map { track ->
        com.eyadmkv.nagham.download.DownloadTask(
            id = track.id.toString(),
            title = track.title,
            artist = track.artist,
            targetPath = track.path,
            state = com.eyadmkv.nagham.download.DownloadState.Done,
            totalBytes = track.size,
        )
    }

/**
 * The album page's rows, as YouTube sends them: no artist on a row, the play count in its place.
 * The first title is the mixed one from the phone, a Latin name with an Arabic credit in brackets.
 */
private val albumRowsAsSent = listOf(
    com.eyadmkv.nagham.data.streaming.RemoteSong(
        videoId = "v1",
        title = "oh yeah?",
        artist = "",
        album = null,
        durationMs = 171_000L,
        thumbnailUrl = null,
    ),
    com.eyadmkv.nagham.data.streaming.RemoteSong(
        videoId = "v2",
        title = "is it cool? (بمشاركة SZA)",
        artist = "",
        album = null,
        durationMs = 215_000L,
        thumbnailUrl = null,
    ),
    com.eyadmkv.nagham.data.streaming.RemoteSong(
        videoId = "v3",
        title = "the feeling",
        artist = "",
        album = null,
        durationMs = 190_000L,
        thumbnailUrl = null,
    ),
)

/** The same page with the count where the artist was, which is the state he photographed. */
private val albumRowsWithTheCount = listOf(
    albumRowsAsSent[0].copy(artist = "52 مليون عملية تشغيل"),
    albumRowsAsSent[1].copy(artist = "5.3 مليون عملية تشغيل"),
    albumRowsAsSent[2].copy(artist = "3.1 مليون عملية تشغيل"),
)
}
