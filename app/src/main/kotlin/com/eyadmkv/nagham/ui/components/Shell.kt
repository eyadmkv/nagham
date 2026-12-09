package com.eyadmkv.nagham.ui.components

import com.eyadmkv.nagham.ui.S

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.playback.PlayerUiState
import com.eyadmkv.nagham.ui.theme.LocalReduceMotion
import com.eyadmkv.nagham.ui.theme.NaghamType

/** The four destinations of the floating pill bar (DESIGN.md §18). */
enum class Destination(val route: String, val icon: Int, val label: String) {
    Listen("home", Ic.headphones, S.s072),
    Library("library", Ic.library, S.s128),
    Search("search", Ic.search, S.s088),
    Settings("settings", Ic.settings, S.s086),
}

/**
 * The floating pill navigation: 12dp insets, 56dp tall, 28dp radius, icons only, with a
 * 46x32dp indicator capsule at 17% primary behind the active destination. Each destination
 * keeps its name as an accessible name, and the active one is marked selected, which is what
 * replaces the visible label.
 */
@Composable
fun PillNav(
    active: Destination,
    onSelect: (Destination) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .frost(
                blur = 26.dp,
                fill = MaterialTheme.colorScheme.surfaceContainerHigh
                    .copy(alpha = if (LocalReduceMotion.current) 1f else 0.70f),
                shape = RoundedCornerShape(28.dp),
            )
            .border(
                1.dp,
                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f),
                RoundedCornerShape(28.dp),
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Destination.entries.forEach { destination ->
            val on = destination == active
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .semantics(mergeDescendants = true) {
                        contentDescription = destination.label
                        selected = on
                    }
                    .clickable { onSelect(destination) },
                contentAlignment = Alignment.Center,
            ) {
                if (on) {
                    Box(
                        Modifier
                            .size(width = 46.dp, height = 32.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.17f)),
                    )
                }
                Ic(
                    destination.icon,
                    24.dp,
                    if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * The mini player capsule: 58dp tall, 16dp radius, artwork at the leading edge, a 36dp play
 * control in `primary` at the trailing edge, and a 2dp progress line along the top edge that
 * fills from the start (the right, in RTL).
 */
@Composable
fun PlayerCapsule(
    player: PlayerUiState,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // The capsule is where the player's container transform starts, so its bounds travel with the tap.
    var bounds by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    val lift = remember { androidx.compose.animation.core.Animatable(0f) }
    val liftScope = androidx.compose.runtime.rememberCoroutineScope()
    val screenPx = androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp *
        androidx.compose.ui.platform.LocalDensity.current.density
    val reduceLift = LocalReduceMotion.current
    Box(
        modifier
            .offset { androidx.compose.ui.unit.IntOffset(0, lift.value.toInt()) }
            .fillMaxWidth()
            .height(58.dp)
            .pointerInput(screenPx) {
                // Drag up on the capsule: it follows the finger; past 25% of the screen or 600dp/s it opens
                // the player, otherwise it springs back (DESIGN.md §9.3).
                val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
                detectVerticalDragGestures(
                    onDragStart = { tracker.resetTracking() },
                    onDragEnd = {
                        val v = tracker.calculateVelocity().y
                        val dp = density
                        if (-lift.value > screenPx * 0.25f || -v / dp > 600f) {
                            ContainerOrigin.rect = bounds
                            onClick()
                        }
                        liftScope.launch {
                            if (reduceLift) lift.snapTo(0f)
                            else lift.animateTo(0f, androidx.compose.animation.core.spring(0.85f, 500f))
                        }
                    },
                    onDragCancel = { liftScope.launch { lift.animateTo(0f) } },
                    onVerticalDrag = { change, delta ->
                        tracker.addPosition(change.uptimeMillis, change.position)
                        liftScope.launch { lift.snapTo((lift.value + delta).coerceAtMost(0f)) }
                    },
                )
            }
            .frost(
                blur = 22.dp,
                fill = MaterialTheme.colorScheme.surfaceContainerHigh
                    .copy(alpha = if (LocalReduceMotion.current) 1f else 0.78f),
                shape = RoundedCornerShape(16.dp),
            )
            .onGloballyPositioned { bounds = it.boundsInRoot() }
            .clickable {
                ContainerOrigin.rect = bounds
                onClick()
            },
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Artwork(uri = player.artUri, size = 40.dp, corner = 6.dp, placeholderGlyph = 18.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    player.title,
                    style = NaghamType.capsuleTitle,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    player.artist,
                    style = NaghamType.capsuleArtist,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onToggle),
                contentAlignment = Alignment.Center,
            ) {
                Ic(
                    if (player.isPlaying) Ic.pause else Ic.play,
                    16.dp,
                    MaterialTheme.colorScheme.primary,
                    contentDescription = if (player.isPlaying) S.s065 else S.s152,
                    modifier = Modifier.glyphPop(player.isPlaying),
                )
            }
            Box(
                Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onNext),
                contentAlignment = Alignment.Center,
            ) {
                Ic(Ic.skipForward, 20.dp, MaterialTheme.colorScheme.onSurface, S.s090)
            }
        }
        // Progress line: 2dp along the top edge, filling from the start edge.
        Box(
            Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .height(2.dp)
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        )
        if (player.progress > 0f) {
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth(player.progress)
                    .height(2.dp)
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}

/**
 * The floating stack: a 124dp scrim from transparent to `surface`, the player capsule, then
 * the pill bar, 14dp above the bottom edge. Screens reserve 84dp for the bar and 152dp of
 * bottom padding for the whole stack (DESIGN.md §18.1).
 */
@Composable
fun BottomStack(
    player: PlayerUiState,
    active: Destination,
    onSelect: (Destination) -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onOpenPlayer: () -> Unit,
    bottomInset: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(124.dp)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.44f to MaterialTheme.colorScheme.surface.copy(alpha = 0.52f),
                        0.80f to MaterialTheme.colorScheme.surface,
                    ),
                ),
        )
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 14.dp + bottomInset),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (player.title.isNotEmpty()) {
                PlayerCapsule(
                    player = player,
                    onToggle = onTogglePlay,
                    onNext = onNext,
                    onClick = onOpenPlayer,
                )
            }
            PillNav(active = active, onSelect = onSelect)
        }
    }
}

/**
 * Every screen sits in this: the content fills the frame and the floating stack rides on top
 * of it, so lists pass under the frosted chrome instead of being cut off by it.
 */
@Composable
fun NaghamScaffold(
    active: Destination,
    player: PlayerUiState,
    onSelect: (Destination) -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onOpenPlayer: () -> Unit,
    showBar: Boolean = true,
    bottomInset: Dp = 0.dp,
    reduceMotion: Boolean = false,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        androidx.compose.runtime.CompositionLocalProvider(
            com.eyadmkv.nagham.ui.theme.LocalReduceMotion provides reduceMotion,
        ) { content() }
        if (showBar) {
            BottomStack(
                player = player,
                active = active,
                onSelect = onSelect,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onOpenPlayer = onOpenPlayer,
                bottomInset = bottomInset,
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
