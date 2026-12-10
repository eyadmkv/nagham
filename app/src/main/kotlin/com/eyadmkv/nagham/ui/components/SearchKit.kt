package com.eyadmkv.nagham.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.eyadmkv.nagham.ui.S
import com.eyadmkv.nagham.ui.theme.NaghamType

/**
 * The search screen's parts: the field, the segmented switch, and the two rows it draws.
 *
 * Metrics are the reference build's (BitChord, GPL-3.0: `SearchField`, `PillSegmentedControl`,
 * `SongRow`, `RecentSearchEntityRow`, `RowMoreButton` in its `sharedUi`), which is what the
 * owner asked for. What is Nagham's: Cairo and its weights, M3 role names rather than literal
 * greys, the 6dp artwork radius, and every leading/trailing edge written as start/end so the
 * same file is right in Arabic and in English.
 *
 * These rows are shared on purpose. Every list in the app is meant to end up on them, so the
 * geometry lives here once rather than being copied per screen.
 */

/** Page gutter, as every other page in the app sets it. */
val SearchGutter: Dp = 16.dp

/** Where a row's divider starts: clear of the 52dp artwork and the 16dp gap before it. */
val SearchDividerInset: Dp = 84.dp

/** The album row's number column: BitChord's own 24dp, so a numbered row reads the same. */
private val TrackNumberWidth: Dp = 24.dp

/** A row's trailing padding: narrower than the gutter, because the overflow hangs into it. */
private val RowTrailing: Dp = 8.dp

/**
 * The search field: a 52dp pill, the magnifier doubling as the submit button, the hint giving
 * way to what is typed, and a clear button once there is something to clear.
 */
@Composable
fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    placeholder: String,
    /** What the glyph is called out loud: it is a button, so it needs a name. */
    submitLabel: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(start = 14.dp, end = RowTrailing),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // The glyph is the button: it is the search affordance on every platform, and once
        // the keyboard's own key is the only way in, a decorative one is a lie.
        Box(
            Modifier
                .size(24.dp)
                .clip(CircleShape)
                .clickable(enabled = query.isNotBlank(), onClick = onSubmit),
            contentAlignment = Alignment.Center,
        ) {
            Ic(Ic.search, 20.dp, MaterialTheme.colorScheme.onSurfaceVariant, submitLabel)
        }
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = NaghamType.searchFieldText,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = NaghamType.searchFieldText.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        // Emptying the field is also how the recent searches are got back to, so it has to be
        // one tap rather than a held backspace.
        if (query.isNotEmpty()) {
            Box(
                Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable { onQueryChange("") },
                contentAlignment = Alignment.Center,
            ) {
                Ic(Ic.close, 18.dp, MaterialTheme.colorScheme.onSurfaceVariant, S.s232)
            }
        }
    }
}

/**
 * The segmented switch: a 42dp track, 4dp of inset, the selected segment a full pill.
 *
 * Two options split the track evenly; more than two take the width their labels need and
 * scroll, which is why the last one is cut off rather than shrunk into illegibility. BitChord
 * slides the pill between segments; here the selection changes colour over 150ms instead,
 * which is the motion DESIGN.md §9.2 specifies for a chip selection, and the still is the same.
 */
@Composable
fun PillSegmentedControl(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    val scrolls = options.size > 2
    val scrollState = rememberScrollState()
    Box(
        modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(21.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(4.dp),
    ) {
        // The fade sits on a box the size of the track's inner area, not on the scrolling row:
        // the row is as wide as its labels, so a gradient drawn on it would land off screen and
        // the track's own fill would be eaten away with it.
        // The fade only when there is something past the edge: with the five filters fitting at
        // 360dp the row is not scrolling, and a fade would dim a label that is fully visible.
        // Only while there is more in the trailing direction. At the end of the scroll the last
        // label is fully in view and must not be dimmed by a mask for content that is behind it.
        val overflow = scrolls && scrollState.canScrollForward
        Box(Modifier.fillMaxSize().then(if (overflow) Modifier.fadeTrailing(28.dp) else Modifier)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    // Scrolling only when the labels do not fit: a scrollable row measures its
                    // children with an unbounded width, and weights cannot split an unbounded
                    // width, so the two-option case must not be wrapped in one.
                    .then(if (scrolls) Modifier.horizontalScroll(scrollState, enabled = true) else Modifier),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                options.forEachIndexed { index, label ->
                    val on = index == selected
                    // DESIGN.md asks for the selection colours to change over 150ms without the
                    // pill moving, so the fill and the label cross-fade where they sit.
                    val fill by animateColorAsState(
                        targetValue = if (on) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                        animationSpec = tween(150),
                        label = "segmentFill",
                    )
                    val ink by animateColorAsState(
                        targetValue = if (on) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onSurface,
                        animationSpec = tween(150),
                        label = "segmentInk",
                    )
                    Box(
                        Modifier
                            // Two options split the track; more than two keep the width their
                            // labels need and scroll, rather than shrinking into illegibility.
                            .then(if (scrolls) Modifier else Modifier.weight(1f))
                            .height(34.dp)
                            .clip(RoundedCornerShape(17.dp))
                            .background(fill)
                            // Selectable rather than clickable: the selected option is then part
                            // of what a screen reader announces, not just a different colour.
                            .selectable(
                                selected = on,
                                role = Role.Tab,
                                onClick = { if (!on) onSelect(index) },
                            )
                            // 9dp, not 18: the search screen's five filters have to be all
                            // visible at 360dp, and the scroll below is the fallback for labels
                            // that are longer than Arabic's, not the way to reach the fifth.
                            .padding(horizontal = if (scrolls) 9.dp else 0.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = NaghamType.segmentLabel,
                            color = ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * A search result: 52dp artwork, the title at 16/600, the second line at 14, the duration in
 * its own column, and the overflow at the row's end.
 */
@Composable
fun SearchResultRow(
    title: String,
    subtitle: String,
    artwork: String?,
    duration: String?,
    playing: Boolean,
    showDivider: Boolean,
    onMore: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** The row could not be played: the second line is why, in the error role. */
    failed: Boolean = false,
    /** The row is opening: its duration gives way to a spinner, so the row does not jump. */
    pending: Boolean = false,
    /**
     * An album page's track number, drawn where a song row draws its sleeve, as BitChord does.
     * Null everywhere else, which is every other list in the app.
     */
    number: String? = null,
) {
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                // No trailing inset: the 36dp overflow button is the inset, so its glyph lands
                // the same distance from the edge as the artwork does on the other side.
                .padding(start = SearchGutter, end = 0.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (number == null) {
                Artwork(uri = artwork, size = 52.dp, corner = 6.dp)
            } else {
                // The number column is BitChord's 24dp, centred in the sleeve's height so the
                // rows stay level, and the row that is playing shows the equaliser in its place.
                Box(Modifier.size(width = TrackNumberWidth, height = 52.dp), contentAlignment = Alignment.Center) {
                    if (playing) {
                        EqualiserBars()
                    } else {
                        Text(
                            text = number,
                            style = NaghamType.searchRowTitle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = if (number == null) 14.dp else SearchGutter, end = 8.dp),
            ) {
                Text(
                    text = title,
                    style = NaghamType.searchRowTitle,
                    // primary means state and almost nothing else: the row that is playing.
                    color = if (playing) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = NaghamType.searchRowSub,
                        color = if (failed) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            if (pending) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
            } else if (!duration.isNullOrBlank()) {
                Text(
                    text = duration,
                    style = NaghamType.duration,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            RowMoreButton(onClick = onMore, label = S.t_more)
        }
        if (showDivider) {
            // The same hairline the grouped lists draw, not a Material divider: one rule for
            // every separator in the app, and it stops where the text starts.
            Box(
                Modifier
                    .padding(start = if (number == null) SearchDividerInset else SearchGutter + TrackNumberWidth + SearchGutter, end = SearchGutter)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
            )
        }
    }
}

/**
 * A recent search: the same 52dp artwork and two lines, with a remove button where a result
 * row has its duration and overflow.
 */
@Composable
fun RecentSearchRow(
    title: String,
    subtitle: String,
    artwork: String?,
    onRemove: () -> Unit,
    onClick: () -> Unit,
    removeLabel: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = SearchGutter, end = RowTrailing, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(uri = artwork, size = 52.dp, corner = 6.dp)
        Column(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp)) {
            Text(
                text = title,
                style = NaghamType.searchRowTitle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = NaghamType.searchRowSub,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .clickable(onClick = onRemove),
            contentAlignment = Alignment.Center,
        ) {
            Ic(Ic.close, 18.dp, MaterialTheme.colorScheme.onSurfaceVariant, removeLabel)
        }
    }
}

/**
 * The vertical three dots at the end of a row. Its circle is a touch target nobody sees, so it
 * is narrower than it draws and hangs into the gutter: the glyph ends where the artwork on the
 * other side begins, rather than a whole button's width short of it.
 */
@Composable
fun RowMoreButton(onClick: () -> Unit, label: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Ic(Ic.moreVertical, 20.dp, MaterialTheme.colorScheme.onSurfaceVariant, label)
    }
}

/** A line of explanation under the field: why a search failed, or that it found nothing. */
@Composable
fun SearchMessage(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = NaghamType.searchRowSub,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
    )
}

/**
 * Out at the trailing edge, deepening over [width]: how a scrolling row says "there is more
 * this way" without drawing an arrow or a hard cut through a word.
 */
private fun Modifier.fadeTrailing(width: Dp): Modifier = composed {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val fade = with(LocalDensity.current) { width.toPx() }
    graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val edge = size.width
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Black, Color.Transparent),
                    // RTL fades the left edge: opaque from 28dp in, transparent at x=0. Doing it
                    // from the right edge instead washes the whole row.
                    startX = if (rtl) fade else edge - fade,
                    endX = if (rtl) 0f else edge,
                ),
                blendMode = BlendMode.DstIn,
            )
        }
}
