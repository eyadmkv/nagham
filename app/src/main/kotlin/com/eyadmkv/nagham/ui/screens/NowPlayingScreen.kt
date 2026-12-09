package com.eyadmkv.nagham.ui.screens

import com.eyadmkv.nagham.ui.S

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.animation.togetherWith
import androidx.compose.ui.Modifier
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.composed
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.eyadmkv.nagham.playback.PlayerUiState
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.components.glyphPop
import com.eyadmkv.nagham.ui.components.IconBtn
import com.eyadmkv.nagham.ui.components.StatefulIconBtn
import com.eyadmkv.nagham.ui.formatDuration
import com.eyadmkv.nagham.ui.theme.NaghamType
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Now Playing. The one screen where the artwork owns the background: the cover runs full
 * bleed behind the top half and fades into the surface, then the title block, the seek bar,
 * the transport with its 68dp FAB and the three footer actions. Render:
 * mockups/screens/04-now-playing.png.
 */
@Composable
fun NowPlayingScreen(
    player: PlayerUiState,
    arabicDigits: Boolean,
    onBack: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Float) -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onLyrics: () -> Unit = {},
    onQueue: () -> Unit = {},
    onTimer: () -> Unit = {},
    favourite: Boolean = false,
    onFavourite: () -> Unit = {},
    onMore: () -> Unit = {},
    topInset: Dp = 0.dp,
    bottomInset: Dp = 0.dp,
    modifier: Modifier = Modifier,
    origin: androidx.compose.ui.geometry.Rect? = null,
    startProgress: Float = 0f,
) {
    var dragFraction by remember { mutableStateOf<Float?>(null) }
    var artDrag by remember { mutableStateOf(0f) }
    val haptics = LocalHapticFeedback.current
    val tap: () -> Unit = { haptics.performHapticFeedback(HapticFeedbackType.LongPress) }
    val progress = dragFraction ?: player.progress
    val elapsedMs = (player.durationMs * progress).toLong()
    val remainingMs = (player.durationMs - elapsedMs).coerceAtLeast(0L)
    val artHeight = 380.dp
    val scope = rememberCoroutineScope()
    val reduceMotion = com.eyadmkv.nagham.ui.theme.LocalReduceMotion.current
    val pull = remember { Animatable(0f) }
    val dismissAt = with(LocalDensity.current) { 150.dp.toPx() }

    // The container transform (DESIGN.md §motion): the screen grows out of the capsule or the
    // album sleeve it was opened from, spring damping 0.85 / stiffness 500, and shrinks back on
    // the way out. With reduce motion on, it is the plain cross-fade the NavHost already runs.
    val grow = remember { Animatable(if (reduceMotion || origin == null) 1f else startProgress) }
    var frame by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    LaunchedEffect(Unit) {
        if (!reduceMotion && origin != null) grow.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = 500f))
    }
    // The screen owns its own exit, so the host does not run a second transition on top of it.
    // Opened from a sleeve or the capsule it shrinks back into that rectangle; opened any other
    // way (a deep link, process death) it fades, which is what the host used to do for it.
    val fade = remember { Animatable(1f) }
    val closePlayer: () -> Unit = {
        if (reduceMotion) {
            onBack()
        } else {
            scope.launch {
                if (origin != null) grow.animateTo(0f, tween(350)) else fade.animateTo(0f, tween(160))
                onBack()
            }
        }
    }
    // The system back gesture and button collapse it the same way the chevron does; without this
    // they popped the route and the player vanished instead of shrinking.
    androidx.activity.compose.BackHandler(enabled = true, onBack = closePlayer)

    Box(
        modifier
            .fillMaxSize()
            .onGloballyPositioned { frame = it.boundsInRoot() }
            .graphicsLayer {
                alpha = fade.value
                val progress = grow.value
                if (origin != null && frame.width > 0f && progress < 1f) {
                    val from = origin.width / frame.width
                    val scale = from + (1f - from) * progress
                    scaleX = scale
                    scaleY = scale
                    translationX = (origin.center.x - frame.center.x) * (1f - progress)
                    translationY = (origin.center.y - frame.center.y) * (1f - progress)
                    clip = true
                    shape = RoundedCornerShape(16.dp.toPx() * (1f - progress))
                }
            }
            .offset { IntOffset(0, pull.value.roundToInt()) }
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { change, delta ->
                        change.consume()
                        scope.launch {
                            // Resistance grows as the screen is pulled down, and barely moves up.
                            val next = pull.value + if (delta > 0) delta * 0.92f else delta * 0.25f
                            pull.snapTo(next.coerceIn(-28f, 6000f))
                        }
                    },
                    onDragEnd = {
                        scope.launch {
                            if (pull.value > dismissAt) {
                                closePlayer()
                                pull.snapTo(0f)
                            } else if (reduceMotion) {
                                pull.snapTo(0f)
                            } else {
                                pull.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow))
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            if (reduceMotion) pull.snapTo(0f)
                            else pull.animateTo(0f, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow))
                        }
                    },
                )
            }
            .background(MaterialTheme.colorScheme.surface),
    ) {
        // The cover, full bleed, fading into the surface so the controls sit on solid ground.
        if (!player.artUri.isNullOrBlank()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(artHeight)
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                val threshold = 96.dp.toPx()
                                when {
                                    artDrag > threshold -> {
                                        tap()
                                        onPrevious()
                                    }
                                    artDrag < -threshold -> {
                                        tap()
                                        onNext()
                                    }
                                }
                                artDrag = 0f
                            },
                            onHorizontalDrag = { _, delta -> artDrag += delta },
                        )
                    },
            ) {
                androidx.compose.animation.Crossfade(
                    targetState = player.artUri,
                    animationSpec = androidx.compose.animation.core.tween(if (reduceMotion) 120 else 400),
                    label = "track-art",
                ) { art ->
                    AsyncImage(
                        model = art,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier
                            .fillMaxSize()
                            .offset { IntOffset(artDrag.roundToInt(), 0) },
                    )
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                0.38f to Color.Transparent,
                                0.62f to MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
                                0.86f to MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                1f to MaterialTheme.colorScheme.surface,
                            ),
                        ),
                )
            }
        }
        // Legibility gradient behind the top row, whatever the cover does.
        Box(
            Modifier
                .fillMaxWidth()
                .height(topInset + 96.dp)
                .background(
                    Brush.verticalGradient(
                        0f to Color(0x7A0A0908),
                        0.46f to Color(0x3D0A0908),
                        1f to Color.Transparent,
                    ),
                ),
        )

        Column(Modifier.fillMaxSize().padding(top = topInset)) {
            Row(
                Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconBtn(Ic.chevronDown, S.s058, onClick = closePlayer, tint = Color(0xFFF6F1EA))
                // "From your device" is only true of the device's own files. A streamed track
                // said it too, which made the pill a decoration instead of information.
                if (!player.isStream) {
                    Row(
                        Modifier
                            .height(26.dp)
                            .clip(CircleShape)
                            .background(Color(0x6B0C0B09))
                            .padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Ic(Ic.smartphone, 13.dp, Color(0xFFF2EDE6))
                        Text(S.s243, style = NaghamType.overline, color = Color(0xFFF2EDE6))
                    }
                }
                IconBtn(Ic.ellipsis, S.s123, onClick = onMore, tint = Color(0xFFF6F1EA))
            }

            Spacer(Modifier.weight(1f))

            // Title block: the track, then the artist and album line, with the heart on the
            // trailing edge.
            Row(
                Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp),
                verticalAlignment = Alignment.Top,
            ) {
                val risePx = with(androidx.compose.ui.platform.LocalDensity.current) { 4.dp.roundToPx() }
                androidx.compose.animation.AnimatedContent(
                    targetState = player.title to player.artist,
                    modifier = Modifier.weight(1f),
                    transitionSpec = {
                        val rise = if (reduceMotion) 0 else risePx
                        (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(if (reduceMotion) 120 else 200)) +
                            androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(200)) { rise }).togetherWith(
                            androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(if (reduceMotion) 120 else 200)))
                    },
                    label = "track-text",
                ) { (shownTitle, shownArtist) ->
                Column(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            com.eyadmkv.nagham.ui.Display.readableName(shownTitle, shownArtist)
                                ?: if (shownTitle.isBlank() && shownArtist.isBlank()) S.s213 else S.track_untitled,
                            style = NaghamType.playerTitle,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Ic(
                            Ic.chevronLeft,
                            17.dp,
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                    Text(
                        com.eyadmkv.nagham.ui.Display.secondLine(shownTitle, shownArtist) ?: "",
                        style = NaghamType.playerSub,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 7.dp),
                    )
                }
                }
                // Filled when it is on, outline when it is not: a recoloured outline is not a
                // state, it reads as the same control twice.
                IconBtn(
                    if (favourite) Ic.heartSolid else Ic.heart,
                    if (favourite) S.s046 else S.s055,
                    onClick = onFavourite,
                    size = 40.dp,
                    glyph = 20.dp,
                    tint = if (favourite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(2.dp))

            Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp)) {
                SeekBar(
                    progress = progress,
                    onScrub = { dragFraction = it },
                    onCommit = {
                        dragFraction?.let(onSeek)
                        dragFraction = null
                    },
                )
                // The bar fills from the start edge, so the elapsed time sits on that side: right in
                // Arabic, left in English.
                val timeColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f)
                val failure = player.failure
                if (failure != null && player.durationMs <= 0L) {
                    // A track that never loaded says why. Two zeros and a dead play button is the
                    // one thing that looks like the app itself broke.
                    Text(
                        com.eyadmkv.nagham.ui.streamFailureText(failure),
                        style = NaghamType.seekTime,
                        color = timeColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth().padding(top = 5.dp),
                    )
                } else Row(
                    Modifier.fillMaxWidth().padding(top = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (com.eyadmkv.nagham.ui.Localized.isRtl) {
                        Text(formatDuration(remainingMs, arabicDigits), style = NaghamType.seekTime, color = timeColor)
                        Text(formatDuration(elapsedMs, arabicDigits), style = NaghamType.seekTime, color = timeColor)
                    } else {
                        Text(formatDuration(elapsedMs, arabicDigits), style = NaghamType.seekTime, color = timeColor)
                        Text(formatDuration(remainingMs, arabicDigits), style = NaghamType.seekTime, color = timeColor)
                    }
                }
            }

            Spacer(Modifier.height(13.dp))

            // Transport: the mirrored order the mockup uses, with the FAB in `primary`.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                StatefulIconBtn(
                    Ic.shuffle,
                    S.s188,
                    on = player.shuffle,
                    onClick = { tap(); onShuffle() },
                )
                // The glyph goes with the action, not with the side: previous is skipBack, next is
                // skipForward, and both flip in Arabic so the pair points outward (DESIGN.md §9,
                // docs/screens/04-now-playing.md "Skip glyphs are mirrored").
                IconBtn(
                    Ic.skipBack,
                    S.s108,
                    onClick = { tap(); onPrevious() },
                    size = 50.dp,
                    glyph = 29.dp,
                    tint = MaterialTheme.colorScheme.onSurface,
                )
                Box(
                    Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable { tap(); onToggle() },
                    contentAlignment = Alignment.Center,
                ) {
                    Ic(
                        if (player.isPlaying) Ic.pause else Ic.play,
                        27.dp,
                        MaterialTheme.colorScheme.onPrimary,
                        contentDescription = if (player.isPlaying) S.s065 else S.s152,
                        modifier = Modifier.glyphPop(player.isPlaying),
                    )
                }
                IconBtn(
                    Ic.skipForward,
                    S.s090,
                    onClick = { tap(); onNext() },
                    size = 50.dp,
                    glyph = 29.dp,
                    tint = MaterialTheme.colorScheme.onSurface,
                )
                // Off, all, one: one carries the numeral inside the loop, so the two on states
                // are not the same picture in the same colour.
                StatefulIconBtn(
                    Ic.repeat,
                    S.s160,
                    on = player.repeat != 0,
                    onClick = { tap(); onRepeat() },
                    badge = if (player.repeat == androidx.media3.common.Player.REPEAT_MODE_ONE)
                        com.eyadmkv.nagham.text.Numerals.format(1, arabicDigits) else null,
                )
            }

            Spacer(Modifier.height(13.dp))

            Row(Modifier.fillMaxWidth().padding(horizontal = 30.dp)) {
                FootAction(S.s117, Ic.lyrics, active = false, modifier = Modifier.weight(1f), onClick = onLyrics)
                FootAction(S.s090, Ic.queue, active = true, modifier = Modifier.weight(1f), onClick = onQueue)
                FootAction(S.s223, Ic.clock, active = false, modifier = Modifier.weight(1f), onClick = onTimer)
            }

            Spacer(Modifier.height(bottomInset + 10.dp))
        }
    }
}

@Composable
private fun FootAction(
    label: String,
    glyph: Int,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val tint = if (active) MaterialTheme.colorScheme.onSurface
    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.56f)
    Column(
        modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Ic(glyph, 21.dp, tint)
        Text(
            label,
            style = NaghamType.footLabel,
            color = tint,
            modifier = Modifier.padding(top = 5.dp),
        )
    }
}

/**
 * The seek bar: a 6dp track, the buffered part, the played part growing from the start edge,
 * and a 15dp round handle. 48dp touch height.
 */
@Composable
internal fun SeekBar(
    progress: Float,
    onScrub: (Float) -> Unit,
    onCommit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var width by remember { mutableStateOf(1f) }
    // DESIGN §9.2: the handle widens while it is held, the track does not change.
    var held by remember { mutableStateOf(false) }
    val handle = animateFloatAsState(if (held) 19f else 15f, tween(120), label = "handle")
    Box(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .onSizeChanged { width = it.width.toFloat() }
            .seekable(onScrub, onCommit, onHold = { held = it }),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)),
        )
        Box(
            Modifier
                .fillMaxWidth(progress)
                .height(6.dp)
                .align(Alignment.CenterStart)
                .clip(RoundedCornerShape(3.dp))
                .background(MaterialTheme.colorScheme.primary),
        )
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .width(1.dp)
                .height(1.dp)
                .background(Color.Transparent),
        )
        // The handle, inset from the start edge by the played fraction.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
            Spacer(Modifier.fillMaxWidth(progress))
            Box(
                Modifier
                    .size(handle.value.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}


/**
 * Seeking by position, not by delta: a touch or drag at x maps straight to a fraction of the track,
 * so it cannot drift from a stale progress value. The direction follows the layout: in RTL the fill
 * grows from the right (fraction = 1 - x / width), in LTR from the left (x / width). The direction is
 * read through a state so a language switch mid-session re-aims the gesture instead of keeping the
 * old side. A tap seeks too.
 */
internal fun Modifier.seekable(
    onScrub: (Float) -> Unit,
    onCommit: () -> Unit,
    onHold: (Boolean) -> Unit = {},
): Modifier = composed {
    val rtl = androidx.compose.runtime.rememberUpdatedState(
        androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl,
    )
    fun frac(x: Float, w: Int) = (if (rtl.value) 1f - x / w else x / w).coerceIn(0f, 1f)
    val scrub = androidx.compose.runtime.rememberUpdatedState(onScrub)
    val commit = androidx.compose.runtime.rememberUpdatedState(onCommit)
    val hold = androidx.compose.runtime.rememberUpdatedState(onHold)
    this
        .pointerInput(Unit) {
            detectTapGestures { offset ->
                scrub.value(frac(offset.x, size.width))
                commit.value()
            }
        }
        .pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragStart = { offset ->
                    hold.value(true)
                    scrub.value(frac(offset.x, size.width))
                },
                onDragEnd = {
                    hold.value(false)
                    commit.value()
                },
                onDragCancel = {
                    hold.value(false)
                    commit.value()
                },
            ) { change, _ ->
                change.consume()
                scrub.value(frac(change.position.x, size.width))
            }
        }
}
