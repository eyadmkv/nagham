package com.eyadmkv.nagham.ui.theme

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val WarmScheme = darkColorScheme(
    primary = Warm.primary,
    onPrimary = Warm.onPrimary,
    primaryContainer = Warm.primaryContainer,
    onPrimaryContainer = Warm.onPrimaryContainer,
    secondary = Warm.secondary,
    onSecondary = Warm.onSecondary,
    secondaryContainer = Warm.secondaryContainer,
    onSecondaryContainer = Warm.onSecondaryContainer,
    tertiary = Warm.tertiary,
    onTertiary = Warm.onTertiary,
    tertiaryContainer = Warm.tertiaryContainer,
    onTertiaryContainer = Warm.onTertiaryContainer,
    background = Warm.surface,
    onBackground = Warm.onSurface,
    surface = Warm.surface,
    onSurface = Warm.onSurface,
    surfaceVariant = Warm.surfaceContainerHigh,
    onSurfaceVariant = Warm.onSurfaceVariant,
    surfaceContainerLowest = Warm.surfaceContainerLowest,
    surfaceContainerLow = Warm.surfaceContainerLow,
    surfaceContainer = Warm.surfaceContainer,
    surfaceContainerHigh = Warm.surfaceContainerHigh,
    surfaceContainerHighest = Warm.surfaceContainerHighest,
    outline = Warm.outline,
    outlineVariant = Warm.outlineVariant,
    error = Warm.error,
    onError = Warm.onError,
)

/**
 * Whether the user asked for less motion. Every animation reads this: when it is on, transitions
 * snap instead of tween, springs become jumps, and nothing slides.
 */
val LocalReduceMotion = androidx.compose.runtime.staticCompositionLocalOf { false }

/**
 * Whether the theme on screen is the artwork's own Material You scheme rather than the selected
 * palette.
 *
 * A surface that has to draw a colour before an artwork gives it one reads this: while it is on,
 * that colour is the scheme's own surface, so a coverless track stands on the theme he approved
 * instead of flashing a colour from BitChord's identity. Off, those surfaces keep BitChord's
 * fallback untouched, which is the app's default look and stays exactly as it was.
 */
val LocalArtworkTheme = androidx.compose.runtime.staticCompositionLocalOf { false }

@Composable
fun NaghamTheme(
    dynamic: Boolean = true,
    palette: String = Palettes.AUTO,
    customAccent: Int = 0xFF29A383.toInt(),
    playingArtwork: String? = null,
    reduceArtworkMotion: Boolean = false,
    // Existing Nagham themes are dark. This also lets both palette branches be rendered.
    dark: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val scheme = when {
        !dark -> lightColorScheme()
        // Auto takes the device's wallpaper colours where the platform offers them, and the
        // warm neutral scheme everywhere else (DESIGN.md §15.2).
        palette == Palettes.AUTO && dynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            dynamicDarkColorScheme(context)
        palette == Palettes.AUTO -> WarmScheme
        else -> Palettes.scheme(palette, androidx.compose.ui.graphics.Color(customAccent))
    }
    // The artwork theme is Material You seeded from the cover: the same palette derivation
    // Android uses for wallpaper colours, so every role in the scheme comes from the seed.
    val artworkScheme = playingArtwork?.takeIf { it.isNotBlank() }
        ?.let { url -> rememberArtworkSeed(url, com.eyadmkv.nagham.data.player.PLAYER_ART_PX) }
        ?.let { seed -> materialArtworkScheme(seed.materialSeed, dark) }
    val effective = artworkScheme ?: scheme
    // Arabic-first: the app is RTL on every device for the Arabic locales; English is LTR.
    CompositionLocalProvider(
        LocalLayoutDirection provides if (com.eyadmkv.nagham.ui.Localized.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
        LocalArtworkTheme provides (artworkScheme != null),
    ) {
        // An artwork theme can turn the page pale while the app was always dark, so the bar's
        // glyphs follow the surface they sit on instead of a fixed assumption. The player sets
        // its own light glyphs afterwards, because its top band carries a scrim for them.
        StatusBarIcons(dark = effective.background.luminance() > 0.5f)
        MaterialTheme(colorScheme = effective, typography = NaghamTypography, content = content)
    }
}

internal fun ArtworkPalette.applyTo(base: ColorScheme): ColorScheme {
    // BitChord's accent is a palette output, not a contrast guarantee for Nagham's text,
    // controls, and selected chips. Move it toward the theme's readable ink only as needed.
    val surfaces = listOf(background, wash, elevated)
    val readableAccent = (0..32).asSequence()
        .map { step -> lerp(accent, onBackground, step / 32f) }
        .firstOrNull { candidate ->
            surfaces.all { surface ->
                artworkContrast(candidate, surface) >= 4.5f &&
                    artworkContrast(candidate, candidate.copy(alpha = 0.18f).compositeOver(surface)) >= 4.5f
            }
        } ?: onBackground
    val accentInk = if (readableAccent.luminance() > 0.179f) Color.Black else Color.White
    return base.copy(
        primary = readableAccent,
        onPrimary = accentInk,
        primaryContainer = elevated,
        onPrimaryContainer = onBackground,
        background = background,
        onBackground = onBackground,
        surface = background,
        onSurface = onBackground,
        surfaceVariant = elevated,
        onSurfaceVariant = onBackgroundVariant,
        surfaceContainerLowest = background,
        surfaceContainerLow = wash,
        surfaceContainer = wash,
        surfaceContainerHigh = elevated,
        surfaceContainerHighest = elevated,
        outlineVariant = divider,
    )
}

private fun artworkContrast(a: Color, b: Color): Float {
    val first = a.luminance()
    val second = b.luminance()
    return (maxOf(first, second) + 0.05f) / (minOf(first, second) + 0.05f)
}

/** The artwork input is the current session item, never the album being browsed. */
internal fun currentThemeArtwork(enabled: Boolean, sessionArt: String?, localArt: String?): String? =
    if (enabled) sessionArt?.takeIf { it.isNotBlank() } ?: localArt?.takeIf { it.isNotBlank() } else null
