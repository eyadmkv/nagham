package com.eyadmkv.nagham.ui.components

import com.eyadmkv.nagham.ui.S

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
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
 * Scroll-driven state of the floating bar (DESIGN.md §18.3): it collapses on a downward scroll
 * past 24dp or a single fast fling, and comes back on 12dp of upward travel or at the top of
 * the list. Any scrolling container inside [NaghamScaffold] feeds it, so a screen does not have
 * to wire anything.
 */
class NavBarSignal(private val density: Float) {
    var collapsed by mutableStateOf(false)
        private set

    private var down = 0f
    private var up = 0f

    fun expand() {
        collapsed = false
        down = 0f
        up = 0f
    }

    val connection =
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                // Scroll deltas are in drag coordinates: moving down the list (finger up) is negative.
                val dy = -consumed.y
                if (dy > 0f) {
                    down += dy
                    up = 0f
                    if (!collapsed && (down > 24f * density || dy > 6f * density)) collapsed = true
                } else if (dy < 0f) {
                    up -= dy
                    down = 0f
                    if (collapsed && up > 12f * density) expand()
                }
                if (available.y > 0.5f && collapsed) expand()
                return Offset.Zero
            }
        }
}

/**
 * Null outside [NaghamScaffold], where there is no bar to collapse.
 *
 * The scaffold provides this and nothing in the app reads it. It is a test seam: ScreenshotTest
 * reads it to hold the live [NavBarSignal] and assert what the bar does across a scroll, so a
 * screen test does not have to plumb the signal through. Not dead production code, and not a
 * public entry point either: do not start reading it from app code.
 */
val LocalNavBarSignal = staticCompositionLocalOf<NavBarSignal?> { null }

/**
 * The frost's fill with no backdrop blur behind it: the design's alpha composited onto the page,
 * not painted flat. 70% of surface-container-high over the page is #252220, which is the colour
 * the mockups composite; the token at full strength is #2C2927 and reads a step too bright.
 *
 * The nav pill makes the same composite at its own call site, so the three pieces of chrome agree.
 */
@Composable
private fun chromeFill(alpha: Float): Color =
    MaterialTheme.colorScheme.surfaceContainerHigh
        .copy(alpha = if (LocalReduceMotion.current) 1f else alpha)
        .compositeOver(MaterialTheme.colorScheme.surface)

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
            .height(NAV_BAR_HEIGHT)
            .frost(
                blur = 26.dp,
                // The one piece of chrome still painting the token flat. The capsule and the
                // collapsed bar already go through chromeFill; the pill did not, so it came out
                // #2C2927 where the mockups composite 70% over the page, #252220.
                fill = chromeFill(0.70f),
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
            .height(CAPSULE_HEIGHT)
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
                            ContainerOrigin.kind = ContainerOrigin.Kind.Capsule
                            ContainerOrigin.rect = bounds
                            // Carry the drag into the expansion, so the player continues from the
                            // finger's position rather than restarting from the capsule.
                            ContainerOrigin.startProgress =
                                (-lift.value / (screenPx * 0.6f)).coerceIn(0f, 0.85f)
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
                fill = chromeFill(0.78f),
                shape = RoundedCornerShape(16.dp),
            )
            .onGloballyPositioned { bounds = it.boundsInRoot() }
            .clickable {
                ContainerOrigin.kind = ContainerOrigin.Kind.Capsule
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
 * The collapsed bar (DESIGN.md §18.2, render 40-home-collapsed.png): one 60dp pill carrying the
 * active destination's glyph, the player itself and the search glyph. The capsule is not a
 * separate surface here, which is what makes it read as one floating element.
 */
@Composable
private fun CollapsedBar(
    active: Destination,
    player: PlayerUiState,
    onSelect: (Destination) -> Unit,
    onTogglePlay: () -> Unit,
    onOpenPlayer: () -> Unit,
    onExpand: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(COLLAPSED_BAR_HEIGHT)
            .frost(
                blur = 26.dp,
                fill = chromeFill(0.70f),
                shape = RoundedCornerShape(30.dp),
            )
            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f), RoundedCornerShape(30.dp))
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .semantics { contentDescription = active.label }
                .clickable(onClick = onExpand),
            contentAlignment = Alignment.Center,
        ) {
            Ic(active.icon, 22.dp, MaterialTheme.colorScheme.primary)
        }
        Row(
            Modifier
                .weight(1f)
                .height(46.dp)
                .clip(RoundedCornerShape(23.dp))
                .clickable(onClick = onOpenPlayer)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Artwork(uri = player.artUri, size = 36.dp, corner = 6.dp, placeholderGlyph = 16.dp)
            Column(Modifier.weight(1f)) {
                Text(
                    player.title,
                    style = NaghamType.capsuleTitleCompact,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    player.artist,
                    style = NaghamType.capsuleArtistCompact,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(onClick = onTogglePlay),
                contentAlignment = Alignment.Center,
            ) {
                Ic(
                    if (player.isPlaying) Ic.pause else Ic.play,
                    15.dp,
                    MaterialTheme.colorScheme.onPrimary,
                    contentDescription = if (player.isPlaying) S.s065 else S.s152,
                    modifier = Modifier.glyphPop(player.isPlaying),
                )
            }
        }
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .semantics { contentDescription = Destination.Search.label }
                .clickable { onSelect(Destination.Search) },
            contentAlignment = Alignment.Center,
        ) {
            Ic(Ic.search, 22.dp, MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * The floating stack: a scrim from transparent to `surface`, the player capsule, then the pill
 * bar, 14dp above the bottom edge. Screens reserve 84dp for the bar and 152dp of bottom padding
 * for the whole stack (DESIGN.md §18.1).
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
    collapsed: Boolean = false,
    onExpand: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val reduce = LocalReduceMotion.current
    Box(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(STACK_SCRIM_HEIGHT)
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        SCRIM_FADE_FRACTION to MaterialTheme.colorScheme.surface,
                        1f to MaterialTheme.colorScheme.surface,
                    ),
                ),
        )
        AnimatedContent(
            targetState = collapsed,
            transitionSpec = {
                (
                    fadeIn(tween(140, delayMillis = 40)) +
                        scaleIn(initialScale = 0.94f, animationSpec = tween(140, delayMillis = 40))
                ).togetherWith(fadeOut(tween(110))) using
                    SizeTransform(
                        clip = false,
                        sizeAnimationSpec = { _, _ ->
                            if (reduce) snap() else spring(dampingRatio = 0.86f, stiffness = 320f)
                        },
                    )
            },
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
            label = "nav-bar",
        ) { isCollapsed ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 14.dp + bottomInset),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (isCollapsed) {
                    // The bar reads the reduce-motion setting for its fill, and this stack sits
                    // outside the provider NaghamScaffold sets above the content. The pill below
                    // is left where it was, reading what it always read.
                    androidx.compose.runtime.CompositionLocalProvider(
                        com.eyadmkv.nagham.ui.theme.LocalReduceMotion provides reduce,
                    ) {
                        CollapsedBar(
                            active = active,
                            player = player,
                            onSelect = onSelect,
                            onTogglePlay = onTogglePlay,
                            onOpenPlayer = onOpenPlayer,
                            onExpand = onExpand,
                        )
                    }
                } else {
                    if (player.title.isNotEmpty()) {
                        androidx.compose.runtime.CompositionLocalProvider(
                            com.eyadmkv.nagham.ui.theme.LocalReduceMotion provides reduce,
                        ) {
                            PlayerCapsule(
                                player = player,
                                onToggle = onTogglePlay,
                                onNext = onNext,
                                onClick = onOpenPlayer,
                            )
                        }
                    }
                    PillNav(active = active, onSelect = onSelect)
                }
            }
        }
    }
}

/**
 * The height of the pill bar.
 */
private val NAV_BAR_HEIGHT = 56.dp

/** The player capsule above it, and the taller bar it becomes when the nav expands. */
private val CAPSULE_HEIGHT = 58.dp
private val COLLAPSED_BAR_HEIGHT = 60.dp

/** The 12dp gap between the two, and the 14dp from the pill to the bottom edge. */
private val STACK_GAP = 12.dp
private val STACK_BOTTOM = 14.dp

/**
 * How far above the stack the scrim fades out.
 *
 * The scrim has to be the height of the stack plus this fade. A scrim shorter than the stack
 * leaves the top of the capsule over bare list, and a list row scrolled to that height reads
 * through the capsule's own fill: a track's clipped title sat level with the capsule's second
 * line on both the album page and home.
 */
private val SCRIM_FADE = 40.dp

/** The stack's own height, taken from the taller of the capsule and the expanded bar. */
private val STACK_HEIGHT = STACK_BOTTOM + NAV_BAR_HEIGHT + STACK_GAP + COLLAPSED_BAR_HEIGHT

private val STACK_SCRIM_HEIGHT = STACK_HEIGHT + SCRIM_FADE

/** Where the scrim reaches `surface` for good: above the top of the stack, not inside it. */
private val SCRIM_FADE_FRACTION = SCRIM_FADE / STACK_SCRIM_HEIGHT

/**
 * Every screen sits in this: the content fills the frame and the floating stack rides on top
 * of it, so lists pass under the frosted chrome instead of being cut off by it.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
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
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    val signal = remember(density) { NavBarSignal(density) }
    // A new screen starts with the bar out; only a scroll collapses it.
    androidx.compose.runtime.LaunchedEffect(active) { signal.expand() }
    val rubber = remember(density) { RubberBandState(density) }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        androidx.compose.runtime.CompositionLocalProvider(
            com.eyadmkv.nagham.ui.theme.LocalReduceMotion provides reduceMotion,
            LocalNavBarSignal provides signal,
            // Our own rubber band replaces the platform stretch (DESIGN.md §9.3).
            androidx.compose.foundation.LocalOverscrollConfiguration provides null,
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    // The band is the outer connection on purpose. It consumes the pull, so a
                    // connection inside it would never see the overscroll: the pill restores
                    // itself from that leftover, and it was dead while the band sat inside.
                    .nestedScroll(rubber.connection)
                    .nestedScroll(signal.connection)
                    .clipToBounds()
                    .graphicsLayer { translationY = if (reduceMotion) 0f else rubber.offset.value },
            ) { content() }
        }
        if (showBar) {
            BottomStack(
                player = player,
                active = active,
                onSelect = onSelect,
                onTogglePlay = onTogglePlay,
                onNext = onNext,
                onOpenPlayer = onOpenPlayer,
                bottomInset = bottomInset,
                collapsed = signal.collapsed && player.title.isNotEmpty(),
                onExpand = { signal.expand() },
                modifier = Modifier.align(Alignment.BottomCenter),
            )
        }
    }
}
