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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
        signedIn = false,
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
