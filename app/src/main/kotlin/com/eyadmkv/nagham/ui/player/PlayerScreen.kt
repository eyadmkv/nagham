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
import androidx.compose.runtime.remember
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eyadmkv.nagham.data.player.LikeStatus
import com.eyadmkv.nagham.data.player.PlaybackPosition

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
    onQueue: () -> Unit = {},
    onAudioOutput: () -> Unit = {},
    activeChip: PlayerChip? = null,
    favourite: Boolean = false,
    onFavourite: () -> Unit = {},
    onMore: () -> Unit = {},
    playbackSource: String? = null,
    lyricStatus: String? = null,
    topInset: Dp = 0.dp,
    bottomInset: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val song = state.song ?: return
    val position = remember { PlaybackPosition() }
    LaunchedEffect(state.positionMs, state.isPlaying) {
        position.report(state.positionMs, isPlaying = state.isPlaying)
    }
    val configuration = LocalConfiguration.current
    // BitChord's screens copy a Material type style and change only its size — the artist line is
    // titleLarge at 20sp. Nagham's own titleLarge carries a line height sized for 17sp, so the
    // copied size clipped the descenders. The player gets a typography whose line heights follow
    // the size that is actually set, and which never trims a descender away.
    val base = MaterialTheme.typography
    fun androidx.compose.ui.text.TextStyle.roomy() =
        copy(lineHeight = (fontSize.value * 1.35f).sp, lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None))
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
    MaterialTheme(typography = playerType) {
    NowPlayingScreen(
        song = song,
        isPlaying = state.isPlaying,
        isLoading = state.failureText != null,
        position = position,
        durationMs = state.durationMs,
        audioVersionSwitching = false,
        qualityUpgraded = false,
        // The queue the lifted sheet shows is Nagham's own, handed in by the caller when it has it.
        queue = listOf(song),
        queueIndex = 0,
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
        onPrevious = onPrevious,
        previousRestarts = { false },
        currentPlaybackSong = { song },
        onBlockedControl = {},
        onSeek = { ms -> onSeek(if (state.durationMs > 0L) ms.toFloat() / state.durationMs else 0f) },
        onSeekFraction = onSeek,
        onToggleShuffle = onShuffle,
        onCycleRepeat = onRepeat,
        onToggleAutoplay = {},
        onJumpTo = {},
        onRemoveFromQueue = {},
        onMoveInQueue = { _, _ -> },
        onClearQueue = {},
        onOpenMenu = onMore,
        onOpenAlbum = {},
        onOpenArtist = { _, _ -> },
        onOpenPlaybackSource = {},
        onListenTogether = {},
        lyrics = null,
        lyricsSource = null,
        lyricsProviderStates = emptyMap(),
        onSelectLyricsProvider = {},
        lyricsUnavailable = false,
        lyricsOffsetOpen = false,
        onDismissLyricsOffset = {},
        windowWidth = configuration.screenWidthDp.dp,
        windowHeight = configuration.screenHeightDp.dp,
        modifier = modifier,
    )
    }
}
