package com.eyadmkv.nagham.ui.screens

import com.eyadmkv.nagham.ui.S

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.eyadmkv.nagham.playback.PlayerUiState
import com.eyadmkv.nagham.ui.arabicDigits
import com.eyadmkv.nagham.ui.arabicSeparators
import com.eyadmkv.nagham.ui.components.Ic
import com.eyadmkv.nagham.ui.theme.Contrast
import com.eyadmkv.nagham.ui.theme.NaghamType
import com.eyadmkv.nagham.ui.theme.PalettePreset
import com.eyadmkv.nagham.ui.theme.Palettes
import com.eyadmkv.nagham.ui.theme.Readout

/** A palette the gate refused, with the numbers that refused it. */
data class Refusal(val detail: String, val numbers: String)

private fun measured(ratio: Double): String =
    arabicSeparators(arabicDigits(Contrast.format(ratio)))

private fun refusalOf(scheme: ColorScheme): Refusal {
    val worst = Palettes.checks(scheme).firstOrNull { !it.pass } ?: Palettes.checks(scheme).first()
    return Refusal(
        detail = S.t_contrast_refusal(worst.label, measured(worst.ratio), measured(worst.needs)),
        numbers = worst.pair + " · " + Contrast.format(worst.ratio) + " / " + Contrast.format(worst.needs),
    )
}

/**
 * The palette list — mockups/screens/20-palette.png. Each preset shows its three anchors and
 * where it comes from; the selected one carries a check. A palette that fails the gate is
 * refused with its measured numbers, never accepted with a warning (DESIGN.md §15.4).
 */
@Composable
fun PaletteScreen(
    selected: String,
    onSelect: (String) -> Unit,
    onOpenCustom: () -> Unit,
    onBack: () -> Unit,
    refusal: Refusal? = null,
    topInset: Dp = 0.dp,
    bottomPadding: Dp = 152.dp,
    modifier: Modifier = Modifier,
) {
    var shown by remember { mutableStateOf(refusal) }
    Column(
        modifier
            .fillMaxSize()
            // The screen paints its own surface. Without this it showed the window behind it,
            // which is why it was the only screen in the mockup comparison that came out white
            // with dark-theme text on top: the text was right and the background was missing.
            .background(MaterialTheme.colorScheme.surface)
            .padding(top = topInset)
            .verticalScroll(rememberScrollState())
            .padding(bottom = bottomPadding),
    ) {
        PaletteAppBar(S.s220, onBack)
        Text(
            S.s083,
            style = NaghamType.breadcrumb,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 2.dp),
        )

        Spacer(Modifier.height(6.dp))
        Palettes.presets.forEach { preset ->
            val scheme = Palettes.schemeFrom(preset.surface, preset.accent, preset.text)
            val allowed = Palettes.passes(scheme)
            PaletteRow(
                preset = preset,
                checked = selected == preset.id && allowed,
                allowed = allowed,
                onClick = {
                    if (allowed) {
                        onSelect(preset.id)
                        shown = null
                    } else {
                        shown = refusalOf(scheme)
                    }
                },
            )
        }
        PaletteRow(
            preset = PalettePreset(
                id = Palettes.CUSTOM,
                label = S.s221,
                provenance = S.s068,
                surface = Palettes.rail.first(),
                accent = Palettes.rail[3],
                text = Palettes.rail[7],
            ),
            checked = selected == Palettes.CUSTOM,
            allowed = true,
            rail = true,
            onClick = onOpenCustom,
        )

        shown?.let { GuardCard(S.s257, it.detail, it.numbers) }

        Text(
            S.s203,
            style = NaghamType.breadcrumb,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp),
        )
    }
}

/**
 * The custom palette — mockups/screens/21-palette-custom.png. One hue rail, the roles it derives,
 * a live preview on the real player card, and the four readouts. Saving is refused while a
 * measurement is under its floor.
 */
@Composable
fun PaletteCustomScreen(
    initialAccent: Color,
    player: PlayerUiState,
    onSave: (Color) -> Unit,
    onBack: () -> Unit,
    topInset: Dp = 0.dp,
    bottomInset: Dp = 0.dp,
    bottomPadding: Dp = 152.dp,
    modifier: Modifier = Modifier,
) {
    var accent by remember { mutableStateOf(initialAccent) }
    var fraction by remember { mutableStateOf(Palettes.fractionOf(initialAccent)) }
    val scheme = Palettes.custom(accent)
    val readouts = Palettes.readouts(scheme)
    val passes = Palettes.passes(scheme)

    Column(
        modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(top = topInset),
    ) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            PaletteAppBar(S.s221, onBack)

            Box(
                Modifier
                    .padding(start = 16.dp, end = 16.dp, top = 10.dp)
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(scheme.primary),
            ) {
                Row(
                    Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            Palettes.name(scheme.primary),
                            style = NaghamType.rowTitle,
                            color = scheme.onPrimary,
                        )
                        Text(
                            Palettes.hex(scheme.primary),
                            style = NaghamType.counter,
                            color = scheme.onPrimary.copy(alpha = 0.7f),
                        )
                    }
                    Ic(Ic.disc, 22.dp, scheme.onPrimary.copy(alpha = 0.85f))
                }
            }

            HueRail(
                fraction = fraction,
                onChange = { value ->
                    fraction = value
                    accent = Palettes.accentAt(value)
                },
            )

            Row(
                Modifier
                    .padding(start = 16.dp, end = 16.dp, top = 20.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                RoleTile(S.s120, Palettes.hex(scheme.primary), scheme.primary, scheme.onPrimary, Modifier.weight(1f))
                RoleTile(S.s101, Palettes.hex(scheme.primaryContainer), scheme.primaryContainer, scheme.onPrimaryContainer, Modifier.weight(1f))
                RoleTile(S.s109, Palettes.hex(scheme.surface), scheme.surfaceContainerHigh, scheme.onSurface, Modifier.weight(1f))
            }

            Row(
                Modifier
                    .padding(start = 16.dp, end = 16.dp, top = 20.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(scheme.surfaceContainerHigh)
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier.size(56.dp).clip(RoundedCornerShape(6.dp)).background(scheme.surfaceContainerHighest),
                ) {
                    if (!player.artUri.isNullOrBlank()) {
                        AsyncImage(
                            model = player.artUri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        player.title.ifBlank { S.s212 },
                        style = NaghamType.capsuleTitle,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        player.artist,
                        style = NaghamType.breadcrumb,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(scheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Ic(Ic.play, 18.dp, scheme.onPrimary)
                }
            }

            Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 18.dp)) {
                readouts.forEach { readout -> ReadoutRow(readout) }
            }

            if (!passes) {
                val refusal = refusalOf(scheme)
                GuardCard(S.s257, refusal.detail, refusal.numbers)
            }
            Spacer(Modifier.height(18.dp))
        }

        Box(
            Modifier
                .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 26.dp + bottomInset)
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(if (passes) scheme.primary else scheme.surfaceContainerHighest)
                .clickable(enabled = passes) { onSave(accent) },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                S.s171,
                style = NaghamType.buttonLabel,
                color = if (passes) scheme.onPrimary else scheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PaletteAppBar(title: String, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Ic(Ic.chevronRight, 22.dp, MaterialTheme.colorScheme.onSurface)
        }
        Text(
            title,
            style = NaghamType.screenTitleCollapsed,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun PaletteRow(
    preset: PalettePreset,
    checked: Boolean,
    allowed: Boolean,
    rail: Boolean = false,
    onClick: () -> Unit,
) {
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.width(48.dp).height(26.dp)) {
                val swatches = listOf(preset.surface, preset.accent, preset.text)
                swatches.forEachIndexed { index, colour ->
                    val shape = when (index) {
                        0 -> RoundedCornerShape(topStart = 7.dp, bottomStart = 7.dp)
                        swatches.lastIndex -> RoundedCornerShape(topEnd = 7.dp, bottomEnd = 7.dp)
                        else -> RoundedCornerShape(0.dp)
                    }
                    val brush = if (rail && index == 0) {
                        Brush.horizontalGradient(Palettes.rail)
                    } else {
                        Brush.horizontalGradient(listOf(colour, colour))
                    }
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clip(shape)
                            .background(brush),
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(
                    preset.label,
                    style = NaghamType.settingsRow,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    preset.provenance,
                    style = NaghamType.breadcrumb,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
            if (checked) {
                Ic(Ic.check, 18.dp, MaterialTheme.colorScheme.primary)
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp)
                .fillMaxWidth()
                .height(1.dp)
                .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        )
    }
}

@Composable
private fun HueRail(fraction: Float, onChange: (Float) -> Unit) {
    BoxWithConstraints(
        Modifier
            .padding(start = 16.dp, end = 16.dp, top = 18.dp)
            .fillMaxWidth()
            .height(14.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(Brush.horizontalGradient(Palettes.rail))
            .pointerInput(Unit) {
                detectTapGestures { offset -> onChange((offset.x / size.width).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    onChange((change.position.x / size.width).coerceIn(0f, 1f))
                }
            },
    ) {
        val travel = (maxWidth - 8.dp).coerceAtLeast(0.dp)
        Box(
            Modifier
                .offset {
                    IntOffset(
                        x = (travel * fraction).roundToPx(),
                        y = (-5).dp.roundToPx(),
                    )
                }
                .width(8.dp)
                .height(24.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFFFFFFFF)),
        )
    }
}

@Composable
private fun RoleTile(label: String, value: String, fill: Color, ink: Color, modifier: Modifier = Modifier) {
    Column(
        modifier
            .height(66.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(fill)
            .padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = NaghamType.cardLabel, color = ink.copy(alpha = 0.8f))
        Text(value, style = NaghamType.footLabel, color = ink)
    }
}

@Composable
private fun ReadoutRow(readout: Readout) {
    Row(
        Modifier.fillMaxWidth().height(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            readout.label,
            style = NaghamType.breadcrumb,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            measured(readout.ratio),
            style = NaghamType.counter,
            color = if (readout.pass) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
        )
        Ic(
            if (readout.pass) Ic.check else Ic.close,
            11.dp,
            if (readout.pass) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

@Composable
private fun GuardCard(title: String, detail: String, numbers: String) {
    val error = MaterialTheme.colorScheme.error
    Row(
        Modifier
            .padding(start = 16.dp, end = 16.dp, top = 14.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(error.copy(alpha = 0.14f))
            .padding(horizontal = 13.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Ic(Ic.close, 18.dp, error)
        Column(Modifier.weight(1f)) {
            Text(title, style = NaghamType.settingsRow, color = error)
            Text(
                detail,
                style = NaghamType.breadcrumb,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 3.dp),
            )
            Text(
                numbers,
                style = NaghamType.footLabel.copy(
                    textDirection = androidx.compose.ui.text.style.TextDirection.Ltr,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}
