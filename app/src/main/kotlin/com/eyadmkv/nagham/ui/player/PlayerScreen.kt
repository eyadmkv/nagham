/*
 * Written for Nagham on 2026-12-10, as part of the BitChord player port
 * (github.com/kushagrasinghx/BitChord, commit 06b6585, GPL-3.0).
 * The arrangement follows BitChord's Now Playing screen; the drawing pieces it uses
 * (chrome ink, the transport motions, the thin scrubber, the frost) are lifted files
 * in this package. No SF Symbols, no SF Pro and no brand marks are used: every glyph
 * here is Nagham's own Lucide set or one of BitChord's 32 own icons, converted.
 */
package com.eyadmkv.nagham.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.eyadmkv.nagham.R
import com.eyadmkv.nagham.ui.S
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.formatDuration
import com.eyadmkv.nagham.ui.formatRemaining
import com.eyadmkv.nagham.ui.theme.LocalReduceMotion
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.abs

/** How close the session's position must come to the drop point before the handle is released. */
private const val SEEK_SETTLE_TOLERANCE_MS = 1_500L

/** And how long the handle is held regardless, so a rejected seek cannot freeze it. */
private const val SEEK_SETTLE_TIMEOUT_MS = 4_000L

/**
 * Now Playing, as the lifted player draws it.
 *
 * One screen, drawn over a blurred copy of its own cover: chrome across the top, the sleeve, the
 * title and credit, the scrubber, the transport row, and the three doors at the bottom (lyrics,
 * queue, sleep timer). Everything it draws comes from [PlayerScreenState], which is the bridge
 * from Nagham's own playback state, so nothing here decides what plays or in what order.
 *
 * @param onSeek gets the fraction the scrubber was released at, not a position, because that is
 * what the media session takes.
 */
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
    /** Which of the three chips is the sheet that is open, if any. */
    activeChip: PlayerChip? = null,
    favourite: Boolean = false,
    onFavourite: () -> Unit = {},
    onMore: () -> Unit = {},
    topInset: Dp = 0.dp,
    bottomInset: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val haze = remember { HazeState() }
    val motion = rememberPlayerPlayPauseMotion(state.isPlaying, active = true, reduceMotion = reduceMotion)
    val skipMotion = rememberPlayerSkipMotion(active = true, reduceMotion = reduceMotion)

    // Where the finger left the scrubber, until the session reports the new position. Without it
    // the handle snaps back to where playback was and then jumps forward once the seek lands.
    //
    // The hold and its two releases are lifted from BitChord's PlayerScrub: wait for the session's
    // own position to agree with the drop point, and give up after a few seconds whatever it says,
    // because a clamped or rejected seek would otherwise leave the handle frozen for the track.
    // Tolerance is absolute, not a share of the duration: the wall-clock gap is what the eye sees.
    var drag by remember { mutableStateOf<Float?>(null) }
    var pendingSeek by remember { mutableStateOf<Float?>(null) }
    val shown = drag ?: pendingSeek ?: state.progress

    LaunchedEffect(pendingSeek, state.durationMs) {
        val target = pendingSeek ?: return@LaunchedEffect
        if (state.durationMs <= 0L) return@LaunchedEffect
        snapshotFlow { state.positionMs }
            .first { positionMs -> abs(positionMs - (target * state.durationMs).toLong()) < SEEK_SETTLE_TOLERANCE_MS }
        pendingSeek = null
    }
    LaunchedEffect(pendingSeek) {
        if (pendingSeek == null) return@LaunchedEffect
        delay(SEEK_SETTLE_TIMEOUT_MS)
        pendingSeek = null
    }
    LaunchedEffect(state.song?.videoId) { pendingSeek = null }

    val ink = Color.White
    val soft = Color.White.copy(alpha = 0.7f)
    val dim = Color.White.copy(alpha = 0.45f)

    Box(modifier.fillMaxSize().background(Color.Black)) {
        // The cover, filling the screen and blurred past recognition, so the sleeve has something
        // of its own colour behind it. The blur is a render effect: below API 31 the plain scaled
        // cover and the scrim underneath it carry the same job.
        val cover = state.artUri
        if (cover != null) {
            AsyncImage(
                model = cover,
                contentDescription = "",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.25f
                        scaleY = 1.25f
                    }
                    .then(if (renderEffectBlurSupported) Modifier.blur(72.dp) else Modifier)
                    .then(with(PlayerFrost) { Modifier.source(haze) }),
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = if (cover == null) 1f else 0.42f),
                        0.45f to Color.Black.copy(alpha = if (cover == null) 1f else 0.30f),
                        1f to Color.Black.copy(alpha = if (cover == null) 1f else 0.72f),
                    ),
                ),
        )

        Column(Modifier.fillMaxSize()) {
            // ---- chrome ----
            Row(
                Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .height(56.dp)
                    .then(with(PlayerFrost) { Modifier.overlay(haze) })
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayerIconButton(onClose, S.s058, Modifier) {
                    Ic(R.drawable.ic_chevron_down, 24.dp, ink)
                }
                Text(
                    text = state.album ?: S.s265,
                    color = soft,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                )
                PlayerIconButton(onMore, S.s123, Modifier) {
                    Ic(R.drawable.ic_ellipsis, 22.dp, ink)
                }
            }

            Spacer(Modifier.height(topInset))

            // ---- sleeve ----
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 34.dp)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.White.copy(alpha = 0.06f)),
            ) {
                if (cover != null) {
                    AsyncImage(
                        model = cover,
                        contentDescription = "",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Ic(R.drawable.ic_music, 46.dp, dim)
                    }
                }
            }

            Spacer(Modifier.height(26.dp))

            // ---- title, credit, favourite ----
            Row(
                Modifier.fillMaxWidth().padding(start = 34.dp, end = 26.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = state.title,
                        color = ink,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (state.artist.isNotEmpty()) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = state.artist,
                            color = soft,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                PlayerIconButton(onFavourite, S.s123, Modifier) {
                    Ic(
                        if (favourite) R.drawable.ic_heart_solid else R.drawable.ic_heart,
                        22.dp,
                        if (favourite) ink else soft,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // ---- scrubber ----
            ThinSlider(
                value = shown,
                onValueChange = { drag = it },
                onValueChangeFinished = {
                    drag?.let { dropped ->
                        pendingSeek = dropped
                        onSeek(dropped)
                    }
                    drag = null
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 34.dp),
                idleHeight = 7.dp,
                activeHeight = 12.dp,
            )
            Row(
                Modifier.fillMaxWidth().padding(start = 34.dp, end = 34.dp, top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatDuration((state.durationMs * shown).toLong(), arabicDigits),
                    color = dim,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = formatRemaining((state.durationMs * (1f - shown)).toLong(), arabicDigits),
                    color = dim,
                    fontSize = 12.sp,
                )
            }

            // ---- why it will not play, in Nagham's own words ----
            val failure = state.failureText
            if (failure != null) {
                Text(
                    text = failure,
                    color = Color(0xFFFFB4AB),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 34.dp, vertical = 10.dp),
                )
            }

            Spacer(Modifier.weight(1f))

            // ---- transport ----
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 30.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayerIconButton(onShuffle, S.s188, Modifier) {
                    Ic(R.drawable.ic_shuffle, 20.dp, if (state.shuffle) ink else dim)
                }
                PlayerIconButton(onPrevious, S.s117, Modifier, enabled = state.hasPrevious) {
                    PlayerSkipGlyph(
                        motion = skipMotion,
                        contentDescription = "",
                        tint = if (state.hasPrevious) ink else dim,
                        modifier = Modifier.size(34.dp).then(if (rtl) Modifier.mirror() else Modifier),
                        previous = true,
                    )
                }
                // The play/pause glyph is the lifted morph: two contours that move into each other
                // rather than two icons that swap.
                Box(
                    Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.10f))
                        .clickable(role = Role.Button, onClick = onToggle),
                    contentAlignment = Alignment.Center,
                ) {
                    PlayerPlayPauseGlyph(
                        motion = motion,
                        play = ImageVector.vectorResource(R.drawable.ic_transport_play),
                        pause = ImageVector.vectorResource(R.drawable.ic_transport_pause),
                        playPainter = painterResource(R.drawable.ic_transport_play),
                        pausePainter = painterResource(R.drawable.ic_transport_pause),
                        contentDescription = "",
                        tint = ink,
                        modifier = Modifier.size(34.dp).then(if (rtl) Modifier.mirror() else Modifier),
                    )
                }
                PlayerIconButton(onNext, S.s117, Modifier, enabled = state.hasNext) {
                    PlayerSkipGlyph(
                        motion = skipMotion,
                        contentDescription = "",
                        tint = if (state.hasNext) ink else dim,
                        modifier = Modifier.size(34.dp).then(if (rtl) Modifier.mirror() else Modifier),
                        previous = false,
                    )
                }
                PlayerIconButton(onRepeat, S.s160, Modifier) {
                    Ic(
                        R.drawable.ic_repeat,
                        20.dp,
                        if (state.repeat > 0) ink else dim,
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // ---- the three chips: lyrics, queue, audio output ----
            Row(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = bottomInset)
                    .padding(horizontal = 22.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayerChipButton(
                    label = S.s117,
                    active = activeChip == PlayerChip.Lyrics,
                    onClick = onLyrics,
                    modifier = Modifier.weight(1f),
                ) {
                    Ic(R.drawable.ic_text_quote, 16.dp, LocalContentColor.current)
                }
                PlayerChipButton(
                    label = S.s198,
                    active = activeChip == PlayerChip.Queue,
                    onClick = onQueue,
                    modifier = Modifier.weight(1f),
                ) {
                    Ic(R.drawable.ic_list_music, 16.dp, LocalContentColor.current)
                }
                PlayerChipButton(
                    label = S.t_audio_output,
                    active = activeChip == PlayerChip.AudioOutput,
                    onClick = onAudioOutput,
                    modifier = Modifier.weight(1f),
                ) {
                    Ic(R.drawable.ic_headphones, 16.dp, LocalContentColor.current)
                }
            }
        }
    }
}

/** The three doors under the transport, in the order he asked for them. */
enum class PlayerChip { Lyrics, Queue, AudioOutput }

/**
 * A chip: the Nagham icon, then its name, in a pill. The open one is drawn in the app's primary
 * colour, the rest in the chrome ink.
 */
@Composable
private fun PlayerChipButton(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val tint = if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.85f)
    Row(
        modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(
                if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                else Color.White.copy(alpha = 0.08f),
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides tint) {
            content()
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                color = tint,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** A glyph that is a button: 44dp of touch target around something drawn much smaller. */
@Composable
private fun PlayerIconButton(
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .size(44.dp)
            .semantics { contentDescription = label }
            .clip(CircleShape)
            .then(if (enabled) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** Mirrors a glyph in a right-to-left layout, so "next" still points the way the queue goes. */
private fun Modifier.mirror(): Modifier = graphicsLayer { scaleX = -1f }
