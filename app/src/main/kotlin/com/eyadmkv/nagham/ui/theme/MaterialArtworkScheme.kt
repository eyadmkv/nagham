/*
 * Material You from the album cover: the seed is quantised and scored the way Material does
 * it, and every role in the scheme comes from Material's own tonal palettes. The colour maths
 * is vendored in com.eyadmkv.nagham.mcu (see third_party/material-color-utilities/PROVENANCE.md);
 * nothing in this file reimplements it.
 */
package com.eyadmkv.nagham.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import com.eyadmkv.nagham.mcu.dynamiccolor.DynamicColor
import com.eyadmkv.nagham.mcu.dynamiccolor.DynamicScheme
import com.eyadmkv.nagham.mcu.dynamiccolor.MaterialDynamicColors
import com.eyadmkv.nagham.mcu.hct.Hct
import com.eyadmkv.nagham.mcu.quantize.QuantizerCelebi
import com.eyadmkv.nagham.mcu.scheme.SchemeTonalSpot
import com.eyadmkv.nagham.mcu.score.Score

/** How many colours the quantiser is allowed to find before scoring picks the seed. */
private const val SEED_MAX_COLORS = 128

/**
 * The seed Material You would take from this cover: quantise the pixels, then score the
 * result. Returns null when the artwork has nothing to quantise.
 */
internal fun materialSeedOf(bitmap: ImageBitmap): Int? {
    val width = bitmap.width
    val height = bitmap.height
    if (width <= 0 || height <= 0) return null
    val pixels = IntArray(width * height)
    bitmap.readPixels(pixels, startX = 0, startY = 0, width = width, height = height)
    val quantized = QuantizerCelebi.quantize(pixels, SEED_MAX_COLORS)
    if (quantized.isEmpty()) return null
    return Score.score(quantized, 1).firstOrNull()
}

/** The same seed, taken from a colour the source already published. */
internal fun materialSeedOf(color: Color): Int = color.toArgb()

/**
 * The full Material You scheme for [seedArgb]. Light and dark are the same seed at the
 * scheme's own tones, so a cover keeps its hue when the app flips.
 */
internal fun materialArtworkScheme(seedArgb: Int, dark: Boolean): ColorScheme {
    val scheme = SchemeTonalSpot(listOf(Hct.fromInt(seedArgb)), dark, 0.0)
    return rolesOf(scheme, dark)
}

private fun rolesOf(scheme: DynamicScheme, dark: Boolean): ColorScheme {
    val colors = MaterialDynamicColors()
    fun role(color: DynamicColor): Color = Color(color.getArgb(scheme))
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val surfaces = listOf(
        role(colors.surface),
        role(colors.surfaceContainer),
        role(colors.surfaceContainerHigh),
    )
    return base.copy(
        // Material guarantees its own text roles, not a label sitting on a chip tinted with the
        // accent: in light mode that lands at 4.34:1. Move the accent toward the scheme's ink
        // only as far as the app's 4.5 gate needs, the same rule the BitChord palette followed.
        primary = readableAccent(role(colors.primary), role(colors.onBackground), surfaces),
        onPrimary = role(colors.onPrimary),
        primaryContainer = role(colors.primaryContainer),
        onPrimaryContainer = role(colors.onPrimaryContainer),
        inversePrimary = role(colors.inversePrimary),
        secondary = role(colors.secondary),
        onSecondary = role(colors.onSecondary),
        secondaryContainer = role(colors.secondaryContainer),
        onSecondaryContainer = role(colors.onSecondaryContainer),
        tertiary = role(colors.tertiary),
        onTertiary = role(colors.onTertiary),
        tertiaryContainer = role(colors.tertiaryContainer),
        onTertiaryContainer = role(colors.onTertiaryContainer),
        background = role(colors.background),
        onBackground = role(colors.onBackground),
        surface = role(colors.surface),
        onSurface = role(colors.onSurface),
        surfaceVariant = role(colors.surfaceVariant),
        onSurfaceVariant = role(colors.onSurfaceVariant),
        surfaceTint = role(colors.surfaceTint),
        inverseSurface = role(colors.inverseSurface),
        inverseOnSurface = role(colors.inverseOnSurface),
        error = role(colors.error),
        onError = role(colors.onError),
        errorContainer = role(colors.errorContainer),
        onErrorContainer = role(colors.onErrorContainer),
        outline = role(colors.outline),
        outlineVariant = role(colors.outlineVariant),
        scrim = role(colors.scrim),
        surfaceDim = role(colors.surfaceDim),
        surfaceBright = role(colors.surfaceBright),
        surfaceContainerLowest = role(colors.surfaceContainerLowest),
        surfaceContainerLow = role(colors.surfaceContainerLow),
        surfaceContainer = role(colors.surfaceContainer),
        surfaceContainerHigh = role(colors.surfaceContainerHigh),
        surfaceContainerHighest = role(colors.surfaceContainerHighest),
    )
}

/**
 * [accent] itself when it already clears the gate as text and as a chip label, otherwise the
 * nearest blend toward [ink] that does. Never invents a colour: every step stays on the line
 * between the accent Material chose and the scheme's own ink.
 */
private fun readableAccent(accent: Color, ink: Color, surfaces: List<Color>): Color {
    fun clears(candidate: Color) = surfaces.all { surface ->
        val chip = candidate.copy(alpha = 0.18f).compositeOver(surface)
        contrast(candidate, surface) >= 4.5f && contrast(candidate, chip) >= 4.5f
    }
    if (clears(accent)) return accent
    return (1..32).asSequence()
        .map { step -> lerp(accent, ink, step / 32f) }
        .firstOrNull { clears(it) } ?: ink
}

private fun contrast(a: Color, b: Color): Float {
    val first = a.luminance()
    val second = b.luminance()
    return (maxOf(first, second) + 0.05f) / (minOf(first, second) + 0.05f)
}
