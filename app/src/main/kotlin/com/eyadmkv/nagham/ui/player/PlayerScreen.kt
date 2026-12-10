/*
 * Written for Nagham on 2026-12-10, as part of the BitChord player port
 * (github.com/kushagrasinghx/BitChord, commit 06b6585, GPL-3.0).
 *
 * The player itself is BitChord's own NowPlayingScreen, lifted whole. This is the seam the app
 * calls: Nagham's PlayerScreenState and its transport callbacks in, the lifted screen out. Nothing
 * of the layout lives here.
 */
package com.eyadmkv.nagham.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eyadmkv.nagham.data.lyrics.Lyrics
import com.eyadmkv.nagham.data.lyrics.asPaneLines
import com.eyadmkv.nagham.data.player.LikeStatus
import com.eyadmkv.nagham.data.player.PlaybackPosition
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity

/** The three doors under the player. Kept for the app's navigation; the lifted screen owns its own. */
enum class PlayerChip { Queue, Lyrics, Output }

@Composable
fun PlayerScreen(
    state: PlayerScreenState,
    arabicDigits: Boolean,
    onClose: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Float) -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onLyrics: () -> Unit = {},
    onJumpToQueue: (Int) -> Unit = {},
    onRemoveFromQueue: (Int) -> Unit = {},
    onMoveInQueue: (Int, Int) -> Unit = { _, _ -> },
    onClearQueue: () -> Unit = {},
    onAudioOutput: () -> Unit = {},
    activeChip: PlayerChip? = null,
    favourite: Boolean = false,
    onFavourite: () -> Unit = {},
    onMore: () -> Unit = {},
    /**
     * The album line under the title. BitChord's opens the release the track came from, and the id
     * is the release's own: MediaStore's album id for a file, YouTube's browse id for a stream.
     */
    onOpenAlbum: (String) -> Unit = {},
    /**
     * A credit line. A null id is BitChord's own case: the credit has no channel behind it, so the
     * name has to be looked up, and only an exact match opens anything.
     */
    onOpenArtist: (String?, String) -> Unit = { _, _ -> },
    playbackSource: String? = null,
    lyricStatus: String? = null,
    /**
     * The words for the song on screen, as Nagham parsed them. The pane draws BitChord's model, so
     * they are mapped once per lyric set here; null means the lookup has not come back (or found
     * nothing), which the strip under the artist already has a line for.
     */
    lyrics: Lyrics? = null,
    /**
     * True once the chain has come back with nothing for this song. The pane draws its own
     * placeholder while it waits, so a miss has to be said out loud or the placeholder stays up.
     */
    lyricsUnavailable: Boolean = false,
    topInset: Dp = 0.dp,
    bottomInset: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val song = state.song ?: return
    val position = remember { PlaybackPosition() }
    LaunchedEffect(state.positionMs, state.isPlaying) {
        position.report(
            state.positionMs,
            // The reading carries the moment the session took it. Stamping it on arrival, which
            // the default did, put every sample behind the audio by the time the state took to
            // reach here, which is what the lyrics ran ahead on.
            sampledAtNanos = state.sampledAtNanos.takeIf { it > 0L } ?: System.nanoTime(),
            isPlaying = state.isPlaying,
        )
    }
    // Mapped once per lyric set rather than on every playhead tick: the sweep reads the word
    // timings, the mapping never changes while the same words are on screen.
    val paneLyrics = remember(lyrics) { lyrics?.asPaneLines() }
    val configuration = LocalConfiguration.current
    // The pill at the top of the lifted screen is drawn as a handle, and BitChord collapses the
    // player when it is dragged down. That gesture lives in BitChord's own host, which was not
    // copied, and the screen itself exposes no collapse callback at all — so the seam puts it
    // back, calling the same close the app already passes in. It is armed only in the strip above
    // the artwork: the lyrics list scrolls vertically right under this modifier, and a detector
    // over the whole screen would eat that scroll.
    val density = LocalDensity.current
    val dismissAfter = with(density) { 72.dp.toPx() }
    val handleZone = with(density) { 120.dp.toPx() }
    var dragged by remember { mutableFloatStateOf(0f) }
    var armed by remember { mutableStateOf(false) }
    val collapseDrag = modifier.pointerInput(Unit) {
        detectVerticalDragGestures(
            onDragStart = { offset ->
                armed = offset.y <= handleZone
                dragged = 0f
            },
            onDragCancel = {
                armed = false
                dragged = 0f
            },
            onDragEnd = {
                if (armed && dragged > dismissAfter) onClose()
                armed = false
                dragged = 0f
            },
            onVerticalDrag = { _, amount ->
                if (armed) dragged = (dragged + amount).coerceAtLeast(0f)
            },
        )
    }
    // BitChord's screens copy a Material type style and change only its size — the artist line is
    // titleLarge at 20sp. Nagham's own titleLarge carries a line height sized for 17sp, so the
    // copied size clipped the descenders. The player gets a typography whose line heights follow
    // the size that is actually set, and which never trims a descender away.
    val base = MaterialTheme.typography
    fun androidx.compose.ui.text.TextStyle.roomy() =
        copy(lineHeight = (fontSize.value * 1.6f).sp, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None))
    val playerType = base.copy(
        displayLarge = base.displayLarge.roomy(),
        displayMedium = base.displayMedium.roomy(),
        displaySmall = base.displaySmall.roomy(),
        headlineLarge = base.headlineLarge.roomy(),
        headlineMedium = base.headlineMedium.roomy(),
        headlineSmall = base.headlineSmall.roomy(),
        titleLarge = base.titleLarge.roomy(),
        titleMedium = base.titleMedium.roomy(),
        titleSmall = base.titleSmall.roomy(),
        bodyLarge = base.bodyLarge.roomy(),
        bodyMedium = base.bodyMedium.roomy(),
        bodySmall = base.bodySmall.roomy(),
        labelLarge = base.labelLarge.roomy(),
        labelMedium = base.labelMedium.roomy(),
        labelSmall = base.labelSmall.roomy(),
    )
    // The setting reaches the whole screen from here, so the numbers the copied composables
    // format themselves follow it too. The scrubber takes the same value as a parameter.
    androidx.compose.runtime.CompositionLocalProvider(
        com.eyadmkv.nagham.ui.LocalArabicDigits provides arabicDigits,
    ) {
    MaterialTheme(typography = playerType) {
    NowPlayingScreen(
        song = song,
        isPlaying = state.isPlaying,
        arabicDigits = arabicDigits,
        // A track that failed used to be reported through this flag, so a stream that died came
        // out as a spinner that never stopped — the release notes' "reads as buffering". BitChord's
        // screen has no failure slot, and the app has no snackbar host to put one in, so the flag
        // now means only what it says: still resolving, which is a track with no duration yet and
        // no failure. A failure stops the arc and leaves the transport usable, so play retries.
        isLoading = state.durationMs <= 0L && state.failureText == null,
        position = position,
        durationMs = state.durationMs,
        audioVersionSwitching = false,
        qualityUpgraded = false,
        // The session's own queue, in play order. Read back from the media session rather than
        // kept alongside it, so the panel lists what will actually play, and the actions below
        // act on the session's queue by index.
        queue = state.queue,
        queueIndex = state.queueIndex,
        hasPrevious = state.hasPrevious,
        hasNext = state.hasNext,
        repeatMode = state.repeat,
        shuffleEnabled = state.shuffle,
        autoplayEnabled = false,
        // Nagham has no YouTube account, but it does have favourites, which is what the star on
        // the title row toggles.
        signedIn = true,
        accountName = null,
        likeStatus = if (favourite) LikeStatus.LIKE else LikeStatus.INDIFFERENT,
        onToggleLike = onFavourite,
        onPlayPause = onToggle,
        onNext = onNext,
        // BitChord's Previous restarts the track once it has been playing a moment, and only
        // steps back before that. Nagham's connection always stepped back, so the screen was
        // told there was nothing to restart and the threshold never applied.
        onPrevious = { if (state.positionMs > 3_000L) onSeek(0f) else onPrevious() },
        previousRestarts = { state.positionMs > 3_000L },
        currentPlaybackSong = { song },
        onBlockedControl = {},
        onSeek = { ms -> onSeek(if (state.durationMs > 0L) ms.toFloat() / state.durationMs else 0f) },
        onSeekFraction = onSeek,
        onToggleShuffle = onShuffle,
        onCycleRepeat = onRepeat,
        onToggleAutoplay = {},
        onJumpTo = onJumpToQueue,
        onRemoveFromQueue = onRemoveFromQueue,
        onMoveInQueue = onMoveInQueue,
        onClearQueue = onClearQueue,
        onOpenMenu = onMore,
        onOpenAlbum = onOpenAlbum,
        onOpenArtist = onOpenArtist,
        onOpenPlaybackSource = {},
        onListenTogether = {},
        lyrics = paneLyrics,
        lyricsSource = lyrics?.source,
        // Nagham's repository answers with one lyric set and its source; it keeps no per-provider
        // state to fill the picker sheet with, so the sheet shows nothing rather than a guess.
        lyricsProviderStates = emptyMap(),
        onSelectLyricsProvider = {},
        lyricsUnavailable = lyricsUnavailable,
        lyricsOffsetOpen = false,
        onDismissLyricsOffset = {},
        windowWidth = configuration.screenWidthDp.dp,
        windowHeight = configuration.screenHeightDp.dp,
        modifier = collapseDrag,
    )
    }
    }
}
