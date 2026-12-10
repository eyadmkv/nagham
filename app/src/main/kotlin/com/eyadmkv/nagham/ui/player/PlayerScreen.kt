/*
 * Written for Nagham on 2026-12-10, as part of the BitChord player port
 * (github.com/kushagrasinghx/BitChord, commit 06b6585, GPL-3.0).
 * The layout follows BitChord's own player screen; the components it draws with
 * (frost, play/pause morph, contour-split skips, scrub hold) are lifted files in this package.
 * No SF Symbols, no SF Pro and no brand marks: every glyph is Nagham's own Lucide set.
 */
package com.eyadmkv.nagham.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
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
import coil3.compose.AsyncImage
import com.eyadmkv.nagham.R
import com.eyadmkv.nagham.ui.S
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.formatDuration
import com.eyadmkv.nagham.ui.theme.LocalReduceMotion
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlin.math.abs

/** How close the session's position must come to the drop point before the handle is released. */
private const val SEEK_SETTLE_TOLERANCE_MS = 1_500L

/** And how long the handle is held regardless, so a rejected seek cannot freeze it. */
private const val SEEK_SETTLE_TIMEOUT_MS = 4_000L

/** The cover fills the top of the screen and fades into the black the controls sit on. */
private const val ARTWORK_SHARE = 0.47f

/**
 * Now Playing.
 *
 * One continuous surface: the cover full bleed across the top, blurred and fading into the black
 * the rest of the screen is, then the title, the credit, the lyric line, the scrubber, the
 * transport and the three doors at the bottom. Nothing floats on a card and there is no second
 * copy of the artwork behind anything.
 *
 * Everything it draws comes from [PlayerScreenState], the bridge from Nagham's own playback, so
 * nothing here decides what plays or in what order.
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
    /** Which of the three doors is the sheet that is open, if any. */
    activeChip: PlayerChip? = null,
    favourite: Boolean = false,
    onFavourite: () -> Unit = {},
    onMore: () -> Unit = {},
    /** Where the queue came from, named at the top of the screen. */
    playbackSource: String? = null,
    /** What the lyrics are doing right now, in Nagham's words; null draws no line. */
    lyricStatus: String? = null,
    topInset: Dp = 0.dp,
    bottomInset: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = LocalReduceMotion.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val haze = remember { HazeState() }
    val motion = rememberPlayerPlayPauseMotion(state.isPlaying, active = true, reduceMotion = reduceMotion)
    val skipMotion = rememberPlayerSkipMotion(active = true, reduceMotion = reduceMotion)

    // Where the finger left the scrubber, until the session reports the new position. The hold and
    // its two releases are lifted from BitChord's PlayerScrub: release when the reported position
    // agrees with the drop point, and release anyway after a few seconds so a clamped or rejected
    // seek cannot freeze the handle for the rest of the track.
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
    val soft = Color.White.copy(alpha = 0.62f)
    val dim = Color.White.copy(alpha = 0.45f)
    val cover = state.artUri

    Box(modifier.fillMaxSize().background(Color.Black)) {
        if (cover != null) {
            AsyncImage(
                model = cover,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(ARTWORK_SHARE)
                    .graphicsLayer {
                        scaleX = 1.15f
                        scaleY = 1.15f
                    }
                    .then(if (renderEffectBlurSupported) Modifier.blur(40.dp) else Modifier)
                    .then(with(PlayerFrost) { Modifier.source(haze) }),
            )
            // The fade that makes it one surface: the cover lets go of itself and the screen
            // underneath is simply black.
            Box(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(ARTWORK_SHARE)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.30f),
                            0.45f to Color.Black.copy(alpha = 0.12f),
                            0.78f to Color.Black.copy(alpha = 0.75f),
                            1f to Color.Black,
                        ),
                    ),
            )
        }

        Column(Modifier.fillMaxSize()) {
            Spacer(Modifier.height(topInset))

            // ---- the grabber and where the queue came from ----
            Box(Modifier.fillMaxWidth().height(16.dp), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .size(width = 34.dp, height = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.28f)),
                )
            }
            // Nagham's own name for where the queue came from: the album the track is on, which is
            // what the old player showed at the top of the screen.
            val source = playbackSource ?: state.album
            if (source != null) {
                Text(
                    text = source,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 60.dp, end = 60.dp),
                )
            }

            Spacer(Modifier.weight(1f))

            // ---- title, credit, and the two round buttons on the trailing side ----
            Row(
                Modifier.fillMaxWidth().padding(start = 26.dp, end = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = state.title,
                            color = ink,
                            fontSize = 27.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Ic(R.drawable.ic_chevron_right, 20.dp, soft, modifier = Modifier.padding(start = 6.dp))
                    }
                    if (state.artist.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = state.artist,
                            color = soft,
                            fontSize = 17.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                RoundGlyphButton(
                    label = S.s123,
                    active = favourite,
                    onClick = onFavourite,
                ) {
                    Ic(R.drawable.ic_heart, 18.dp, if (favourite) ink else soft)
                }
                Spacer(Modifier.width(8.dp))
                RoundGlyphButton(label = S.s123, active = false, onClick = onMore) {
                    Ic(R.drawable.ic_ellipsis, 18.dp, soft)
                }
            }

            // ---- the lyric line ----
            if (lyricStatus != null) {
                Text(
                    text = lyricStatus,
                    color = soft,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 26.dp, end = 26.dp, top = 26.dp),
                )
            }

            // ---- scrubber and the two times ----
            PlayerScrubber(
                value = shown,
                onValueChange = { drag = it },
                onValueChangeFinished = {
                    drag?.let { dropped ->
                        pendingSeek = dropped
                        onSeek(dropped)
                    }
                    drag = null
                },
                modifier = Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 18.dp),
            )
            Row(
                Modifier.fillMaxWidth().padding(start = 26.dp, end = 26.dp, top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatDuration((state.durationMs * shown).toLong(), arabicDigits),
                    color = soft,
                    fontSize = 12.sp,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = "-" + formatDuration((state.durationMs * (1f - shown)).toLong(), arabicDigits),
                    color = soft,
                    fontSize = 12.sp,
                )
            }

            val failure = state.failureText
            if (failure != null) {
                Text(
                    text = failure,
                    color = Color(0xFFFFB4AB),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 26.dp, vertical = 8.dp),
                )
            }

            Spacer(Modifier.weight(0.85f))

            // ---- transport: previous, play/pause, next ----
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 34.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlyphButton(onPrevious, S.s117, Modifier, enabled = state.hasPrevious) {
                    PlayerSkipGlyph(
                        motion = skipMotion,
                        contentDescription = "",
                        tint = if (state.hasPrevious) ink else dim,
                        modifier = Modifier.size(42.dp).then(if (rtl) Modifier.mirror() else Modifier),
                        previous = true,
                    )
                }
                Box(
                    Modifier
                        .size(84.dp)
                        .clip(CircleShape)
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
                        modifier = Modifier.size(52.dp).then(if (rtl) Modifier.mirror() else Modifier),
                    )
                }
                GlyphButton(onNext, S.s117, Modifier, enabled = state.hasNext) {
                    PlayerSkipGlyph(
                        motion = skipMotion,
                        contentDescription = "",
                        tint = if (state.hasNext) ink else dim,
                        modifier = Modifier.size(42.dp).then(if (rtl) Modifier.mirror() else Modifier),
                        previous = false,
                    )
                }
            }

            Spacer(Modifier.weight(0.7f))

            // ---- the three doors: icon over its name ----
            Row(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = bottomInset)
                    .padding(horizontal = 34.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                DoorButton(S.s117, activeChip == PlayerChip.Lyrics, onLyrics) {
                    Ic(R.drawable.ic_text_quote, 24.dp, ink)
                }
                DoorButton(S.t_audio_output, activeChip == PlayerChip.AudioOutput, onAudioOutput) {
                    Ic(R.drawable.ic_radio, 24.dp, ink)
                }
                DoorButton(S.s198, activeChip == PlayerChip.Queue, onQueue) {
                    Ic(R.drawable.ic_list_music, 24.dp, ink)
                }
            }
        }
    }
}

/** The three doors under the transport. */
enum class PlayerChip { Lyrics, AudioOutput, Queue }

/** Icon over its name, in the accent while its sheet is the one open. */
@Composable
private fun DoorButton(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val tint = if (active) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.92f)
    Column(
        Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(26.dp), contentAlignment = Alignment.Center) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides tint,
            ) { content() }
        }
        Spacer(Modifier.height(6.dp))
        Text(text = label, color = tint, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A glyph with 44dp of touch target. */
@Composable
private fun GlyphButton(
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .size(56.dp)
            .semantics { contentDescription = label }
            .clip(CircleShape)
            .then(if (enabled) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** One of the two round outlined buttons on the title row. */
@Composable
private fun RoundGlyphButton(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        Modifier
            .size(38.dp)
            .clip(CircleShape)
            .border(1.dp, Color.White.copy(alpha = if (active) 0.45f else 0.25f), CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * The scrubber: a hairline track, a round handle, and the fill travelling from the start edge.
 *
 * Seeking by position rather than by delta, so a touch maps straight to a fraction of the track
 * and cannot drift from a stale value. The direction follows the layout: in a right-to-left layout
 * the track fills from the right, which is the edge the title starts at.
 */
@Composable
private fun PlayerScrubber(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(
        modifier
            .fillMaxWidth()
            .height(30.dp)
            .pointerInput(rtl) {
                val width = size.width.toFloat().coerceAtLeast(1f)
                fun fraction(x: Float) = (if (rtl) 1f - x / width else x / width).coerceIn(0f, 1f)
                detectHorizontalDragGestures(
                    onDragStart = { offset -> onValueChange(fraction(offset.x)) },
                    onHorizontalDrag = { change, _ -> onValueChange(fraction(change.position.x)) },
                    onDragEnd = { onValueChangeFinished() },
                    onDragCancel = { onValueChangeFinished() },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxWidth().height(30.dp)) {
            val cy = size.height / 2f
            val track = 4.dp.toPx()
            val radius = 7.dp.toPx()
            drawLine(
                color = Color.White.copy(alpha = 0.22f),
                start = Offset(radius, cy),
                end = Offset(size.width - radius, cy),
                strokeWidth = track,
                cap = StrokeCap.Round,
            )
            val travel = (size.width - radius * 2f).coerceAtLeast(1f)
            val played = travel * value.coerceIn(0f, 1f)
            val startX = if (rtl) size.width - radius else radius
            val endX = if (rtl) size.width - radius - played else radius + played
            drawLine(
                color = Color.White,
                start = Offset(startX, cy),
                end = Offset(endX, cy),
                strokeWidth = track,
                cap = StrokeCap.Round,
            )
            drawCircle(Color.White, radius, Offset(endX, cy))
        }
    }
}

/** Mirrors a glyph in a right-to-left layout, so "next" still points the way the queue goes. */
private fun Modifier.mirror(): Modifier = graphicsLayer { scaleX = -1f }
