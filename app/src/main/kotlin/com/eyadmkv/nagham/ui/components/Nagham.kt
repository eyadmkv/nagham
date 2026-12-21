package com.eyadmkv.nagham.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.eyadmkv.nagham.R

/**
 * The icon set is Lucide, converted to vectors by scripts/lucide_to_vectors.py (DESIGN.md §16).
 * Nothing in the app draws a glyph, an emoji or a text arrow.
 */
object Ic {
    val ellipsis = R.drawable.ic_ellipsis

    /** The vertical three dots: every row's overflow. `ellipsis` is the horizontal one. */
    val moreVertical = R.drawable.ic_more_vertical
    val play = R.drawable.ic_play_solid
    val pause = R.drawable.ic_pause_solid
    val skipBack = R.drawable.ic_skip_back
    val skipForward = R.drawable.ic_skip_forward
    val shuffle = R.drawable.ic_shuffle
    val repeat = R.drawable.ic_repeat
    val heart = R.drawable.ic_heart
    val heartSolid = R.drawable.ic_heart_solid

    /**
     * The ids that encode travel rather than a position, so they have to point the other way in
     * Arabic: a skip-forward glyph is drawn pointing right, and in RTL "next" is to the left.
     * Shuffle, repeat, the chevrons, play/pause and the grips are not in here - none of them means
     * a direction on screen.
     */
    val mirrorsInRtl: Set<Int> by lazy { setOf(skipBack, skipForward, share, arrowUpRight, rotateCcw) }

    /**
     * Chevrons are named for the job they do, not the way they are drawn: [chevronRight] is the
     * "back" chevron and [chevronLeft] the "forward" one, which is why they flip in English and
     * sit still in Arabic. Every other directional glyph flips the other way round.
     */
    fun mirrors(id: Int, rtl: Boolean): Boolean = when {
        id == chevronLeft || id == chevronRight -> !rtl
        id in mirrorsInRtl -> rtl
        else -> false
    }
    val clock = R.drawable.ic_clock
    val lyrics = R.drawable.ic_text_quote
    val queue = R.drawable.ic_list_music
    val headphones = R.drawable.ic_headphones
    val library = R.drawable.ic_library
    val search = R.drawable.ic_search
    val settings = R.drawable.ic_settings
    val folder = R.drawable.ic_folder_open
    val music = R.drawable.ic_music
    val musicNote = R.drawable.ic_music_2
    val chevronDown = R.drawable.ic_chevron_down
    val chevronLeft = R.drawable.ic_chevron_left
    val chevronRight = R.drawable.ic_chevron_right
    val plus = R.drawable.ic_plus
    val check = R.drawable.ic_check
    val close = R.drawable.ic_x
    val grip = R.drawable.ic_grip_vertical
    val share = R.drawable.ic_share_2
    val download = R.drawable.ic_download
    val cloud = R.drawable.ic_cloud
    val moon = R.drawable.ic_moon
    val radio = R.drawable.ic_radio
    val disc = R.drawable.ic_disc_3
    val user = R.drawable.ic_circle_user
    val sliders = R.drawable.ic_sliders_horizontal
    val listPlus = R.drawable.ic_list_plus
    val arrowUpDown = R.drawable.ic_arrow_up_down
    val bug = R.drawable.ic_bug
    val globe = R.drawable.ic_globe
    val smartphone = R.drawable.ic_smartphone
    val type = R.drawable.ic_type
    val rotateCcw = R.drawable.ic_rotate_ccw
    val fileText = R.drawable.ic_file_text
    val arrowUpRight = R.drawable.ic_arrow_up_right
}

@Composable
fun Ic(
    id: Int,
    size: Dp,
    tint: Color,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
) {
    Image(
        painter = painterResource(id),
        contentDescription = contentDescription,
        colorFilter = ColorFilter.tint(tint),
        modifier = modifier.size(size).then(
            if (Ic.mirrors(id, androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl))
                Modifier.graphicsLayer { scaleX = -1f } else Modifier,
        ),
    )
}

/**
 * Artwork everywhere: the 4-5dp radius the conventions pass settled on (DESIGN.md §17), a
 * `surface-container-highest` placeholder with a note glyph when the file has no cover, so
 * the footprint never shifts (DESIGN.md §11).
 */
@Composable
fun Artwork(
    uri: String?,
    size: Dp,
    modifier: Modifier = Modifier,
    corner: Dp = 5.dp,
    placeholderGlyph: Dp = 22.dp,
) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        // The placeholder is always drawn underneath, so a cover that fails to decode leaves
        // the designed footprint instead of a hole (DESIGN.md §11).
        Ic(
            Ic.musicNote,
            placeholderGlyph,
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        )
        if (!uri.isNullOrBlank()) {
            AsyncImage(
                model = uri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** A single large leading-aligned title, with the library line under it (DESIGN.md §17). */
@Composable
fun ScreenTitle(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth()) {
        if (leading != null) {
            Box(Modifier.padding(start = 8.dp, top = 4.dp)) { leading() }
        }
        Text(
            title,
            style = com.eyadmkv.nagham.ui.theme.NaghamType.screenTitle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp),
        )
        if (subtitle != null) {
            Text(
                subtitle,
                style = com.eyadmkv.nagham.ui.theme.NaghamType.summary,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Section head: 17/700 on the leading edge, an optional 12dp action on the trailing edge. */
@Composable
fun SectionHead(
    title: String,
    modifier: Modifier = Modifier,
    count: String? = null,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                title,
                style = com.eyadmkv.nagham.ui.theme.NaghamType.sectionHead,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (count != null) {
                Text(
                    count,
                    style = com.eyadmkv.nagham.ui.theme.NaghamType.chipLabel,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 7.dp),
                )
            }
        }
        if (action != null) {
            Text(
                action,
                style = com.eyadmkv.nagham.ui.theme.NaghamType.sectionAction,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clickable(enabled = onAction != null) { onAction?.invoke() },
            )
        }
    }
}

/**
 * Inset grouped list: 12dp radius, 16dp page margins, hairlines inset to the text edge and
 * never full-bleed (DESIGN.md §17).
 */
@Composable
fun GroupedList(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        content()
    }
}

/**
 * A row inside a [GroupedList]. Home's recents rows are 68dp with 52dp art; the library's
 * are 56dp with 48dp art; both share the same insets and hairline.
 */
@Composable
fun GroupRow(
    title: String,
    subtitle: String,
    artUri: String?,
    modifier: Modifier = Modifier,
    height: Dp = 68.dp,
    artSize: Dp = 52.dp,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    showDivider: Boolean = true,
    playing: Boolean = false,
    highlightTitle: Boolean = false,
    /** Where the hairline starts, when the row's first column is not artwork. */
    dividerStart: Dp? = null,
    onClick: () -> Unit = {},
) {
    Column(modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth().height(height).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            leading?.invoke()
            if (artSize > 0.dp) Box {
                Artwork(uri = artUri, size = artSize, corner = 4.dp, placeholderGlyph = 16.dp)
                if (playing) {
                    // The playing row dims its own cover and puts the equaliser on it.
                    Box(
                        Modifier
                            .size(artSize)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0x9E100E0C)),
                        contentAlignment = Alignment.Center,
                    ) {
                        EqualiserBars()
                    }
                }
            }
            Column(Modifier.weight(1f)) {
                // The row answers the same way everywhere: a name that is not a site or a
                // placeholder, and a second line only when it says something the first does not.
                Text(
                    com.eyadmkv.nagham.ui.Display.readableName(title, subtitle)
                        ?: com.eyadmkv.nagham.ui.S.track_untitled,
                    style = com.eyadmkv.nagham.ui.theme.NaghamType.rowTitle,
                    color = if (playing && highlightTitle) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    com.eyadmkv.nagham.ui.Display.secondLine(title, subtitle) ?: "",
                    style = com.eyadmkv.nagham.ui.theme.NaghamType.rowSub,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
            trailing?.invoke()
        }
        if (showDivider) {
            Box(
                Modifier
                    .padding(start = dividerStart ?: (artSize + 26.dp), end = 14.dp)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            )
        }
    }
}

/** The 44dp translucent play control on the editorial card, white type over the scrim. */
@Composable
fun EditorialCard(
    artUri: String?,
    label: String,
    title: String,
    subtitle: String,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 150.dp,
    onClick: () -> Unit = {},
    playing: Boolean = false,
    progress: Float = 0f,
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Artwork(uri = artUri, size = height, modifier = Modifier.fillMaxSize(), corner = 14.dp, placeholderGlyph = 34.dp)
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.10f),
                        0.52f to Color.Black.copy(alpha = 0.45f),
                        1f to Color.Black.copy(alpha = 0.88f),
                    ),
                ),
        )
        Text(
            label,
            style = com.eyadmkv.nagham.ui.theme.NaghamType.cardLabel,
            color = Color.White,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp)
                .clip(CircleShape)
                .background(Color(0x85180C0A))
                .padding(horizontal = 10.dp, vertical = 5.dp),
        )
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = 15.dp, end = 62.dp, bottom = 13.dp),
        ) {
            Text(
                title,
                style = com.eyadmkv.nagham.ui.theme.NaghamType.editorialTitle,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle,
                style = com.eyadmkv.nagham.ui.theme.NaghamType.editorialSub,
                color = Color.White.copy(alpha = 0.76f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        HeroPlayRing(
            playing = playing,
            progress = progress,
            onClick = onPlay,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(13.dp),
        )
    }
}

/**
 * The hero play control, drawn the way the editorial card draws it (mockups/screens/39): a ring
 * around the glyph, not a filled disc. The ring is the progress bar - the arc fills as the track
 * plays, from the top and clockwise in a left-to-right layout, counter-clockwise in Arabic - so the
 * control that starts the music also says how far into it you are.
 *
 * The arc follows position with a linear tween: a spring overshoots and then settles backwards,
 * which reads as the song jumping. Reduce motion snaps the arc instead of animating it, and the
 * value it snaps to is still the real position, so nothing lurches.
 */
@Composable
fun HeroPlayRing(
    playing: Boolean,
    progress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val reduce = com.eyadmkv.nagham.ui.theme.LocalReduceMotion.current
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current ==
        androidx.compose.ui.unit.LayoutDirection.Rtl
    val target = progress.coerceIn(0f, 1f)
    val shownState = androidx.compose.animation.core.animateFloatAsState(
        targetValue = target,
        animationSpec = if (reduce) {
            androidx.compose.animation.core.snap()
        } else {
            androidx.compose.animation.core.tween(
                durationMillis = 480,
                easing = androidx.compose.animation.core.LinearEasing,
            )
        },
        label = "hero-arc",
    )
    val shown = shownState.value
    val ring = Color.White
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            // The mockup sets the ring on a dark translucent disc so it reads over any cover;
            // without it the ring disappears into a light sleeve.
            .background(Color.Black.copy(alpha = 0.34f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val stroke = 1.2.dp.toPx()
            val inset = stroke / 2f
            val box = androidx.compose.ui.geometry.Size(
                width = this.size.width - stroke,
                height = this.size.height - stroke,
            )
            drawArc(
                color = ring.copy(alpha = 0.50f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                size = box,
                style = androidx.compose.ui.graphics.drawscope.Stroke(stroke),
            )
            if (shown > 0f) {
                drawArc(
                    color = ring,
                    startAngle = -90f,
                    sweepAngle = if (rtl) -360f * shown else 360f * shown,
                    useCenter = false,
                    topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                    size = box,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = stroke * 2f,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round,
                    ),
                )
            }
        }
        Ic(if (playing) Ic.pause else Ic.play, 17.dp, ring)
    }
}

/** A 40dp circular icon button (DESIGN.md §8). */
@Composable
fun IconBtn(
    id: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    glyph: Dp = 22.dp,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Box(
        modifier.size(size).clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Ic(id, glyph, tint, contentDescription)
    }
}

/**
 * A secondary transport control that has an on state (shuffle, repeat). The mockup signals "on"
 * two ways at once, because colour alone is not a state: the glyph turns `primary` and a 4dp dot
 * appears under it (mockups/source/screens/04-now-playing.html, `.sec.on::after`). [badge] puts a
 * numeral inside the glyph, which is how repeat-one reads differently from repeat-all.
 */
@Composable
fun StatefulIconBtn(
    id: Int,
    contentDescription: String,
    on: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    glyph: Dp = 20.dp,
    badge: String? = null,
) {
    val tint = if (on) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.62f)
    Box(
        modifier.size(size).clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Ic(id, glyph, tint, contentDescription)
        if (badge != null) {
            androidx.compose.material3.Text(
                badge,
                color = tint,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.offset(y = (-0.5).dp),
            )
        }
        if (on) {
            Box(
                Modifier
                    .offset(y = (size / 2 - 7.dp))
                    .size(4.dp)
                    .background(tint, CircleShape),
            )
        }
    }
}

/** The small trailing glyph on a row: play, or pause on the row that is playing. */
@Composable
fun RowGlyph(playing: Boolean, onSurface: Color, primary: Color, onClick: () -> Unit) {
    Box(Modifier.size(28.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Ic(if (playing) Ic.pause else Ic.play, 14.dp, if (playing) primary else onSurface)
    }
}

/** Divider used by plain (non-grouped) lists: inset past the artwork, 16dp at the end. */
@Composable
fun InsetDivider(
    start: Dp = 76.dp,
    end: Dp = 16.dp,
    alpha: Float = 0.6f,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .padding(start = start, end = end)
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = alpha)),
    )
}

@Composable
fun VSpace(dp: Dp) = Spacer(Modifier.height(dp))

@Composable
fun HSpace(dp: Dp) = Spacer(Modifier.width(dp))

/** Paints a painter at a fixed size; used for the few places a raw drawable is needed. */
@Composable
fun Glyph(painter: Painter, size: Dp, tint: Color) {
    Image(painter, contentDescription = null, colorFilter = ColorFilter.tint(tint), modifier = Modifier.size(size))
}

/** Four bars in `primary`, the marker on the row that is playing. */
@Composable
fun EqualiserBars(modifier: Modifier = Modifier, height: Dp = 13.dp) {
    Row(
        modifier.height(height),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        listOf(0.38f, 0.85f, 0.54f, 1f).forEach { fraction ->
            Box(
                Modifier
                    .size(width = 2.5.dp, height = height * fraction)
                    .clip(RoundedCornerShape(1.dp))
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}

/** The filled action from the album header: 40dp pill in `primary` with its glyph. */
@Composable
fun FilledButton(
    label: String,
    glyph: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** 40dp on the screens that had it; the album page's Play pill is 52dp. */
    height: Dp = 40.dp,
    glyphSize: Dp = 18.dp,
) {
    Row(
        modifier
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(MaterialTheme.colorScheme.primary)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Ic(glyph, glyphSize, MaterialTheme.colorScheme.onPrimary)
        Text(
            label,
            style = com.eyadmkv.nagham.ui.theme.NaghamType.buttonLabel,
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

/**
 * The 52dp circle either side of the album page's Play pill: shuffle on the leading edge, add on
 * the trailing one. A hairline instead of a fill, so the row has one filled control and two that
 * sit back from it.
 */
@Composable
fun CircleActionBtn(
    id: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    glyph: Dp = 22.dp,
    /**
     * Shown but not offered: the hairline and the glyph sit back, and the press does nothing.
     * A browse page's save control is drawn this way, which is how BitChord draws it for a
     * person who cannot save - rather than leaving a hole beside Play.
     */
    enabled: Boolean = true,
) {
    val ink = if (enabled) MaterialTheme.colorScheme.onSurface
    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (enabled) 1f else 0.5f),
                CircleShape,
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Ic(id, glyph, ink, contentDescription)
    }
}

/**
 * The large title that shrinks as content scrolls under it: 34dp at rest, 20dp once the list
 * has moved (DESIGN §17, mockups 39-home-editorial and 40-home-collapsed). The subtitle fades
 * out over the first stretch of the scroll so the title never sits under two lines of grey.
 */
@Composable
fun CollapsingTitle(
    title: String,
    progress: Float,
    modifier: Modifier = Modifier,
    topRest: androidx.compose.ui.unit.Dp = 10.dp,
    subtitle: (@Composable () -> Unit)? = null,
) {
    val p = progress.coerceIn(0f, 1f)
    val type = com.eyadmkv.nagham.ui.theme.NaghamType
    val style = type.screenTitle.copy(
        fontSize = lerp(type.screenTitle.fontSize, type.screenTitleCollapsed.fontSize, p),
        lineHeight = lerp(type.screenTitle.lineHeight, type.screenTitleCollapsed.lineHeight, p),
    )
    Column(modifier.fillMaxWidth()) {
        Text(
            title,
            style = style,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = lerp(topRest, 0.dp, p)),
        )
        if (subtitle != null) {
            Box(Modifier.alpha((1f - p * 1.7f).coerceIn(0f, 1f))) { subtitle() }
        }
    }
}
