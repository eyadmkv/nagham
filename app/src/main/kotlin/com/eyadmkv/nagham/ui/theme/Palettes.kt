package com.eyadmkv.nagham.ui.theme

import com.eyadmkv.nagham.ui.S

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * The palette system from DESIGN.md §15: a preset is three anchor colours with provenance, and
 * every role the app draws is derived from them. Chrome stays neutral (§15.3): only the accent
 * and its container carry chroma.
 */
data class PalettePreset(
    val id: String,
    val label: String,
    val provenance: String,
    val surface: Color,
    val accent: Color,
    val text: Color,
)

/** One line of the contrast gate: a measured ratio against what it has to clear. */
data class Readout(val label: String, val ratio: Double, val needs: Double, val pair: String = "") {
    val pass: Boolean get() = ratio >= needs
}

object Palettes {

    const val AUTO = "auto"
    const val CUSTOM = "custom"

    /** The neutral surface and text every derived palette keeps; only the accent varies. */
    val neutralSurface = Color(0xFF111111)
    val neutralText = Color(0xFFEEEEEE)

    val auto: PalettePreset get() = PalettePreset(
        id = AUTO,
        label = S.s161,
        provenance = S.s244,
        surface = Color(0xFF111112),
        accent = Color(0xFFBC917C),
        text = Color(0xFFEAEAEA),
    )

    /** Presets, in the order DESIGN.md §15.2 judges them. Solarized is left out: 5.6:1 body. */
    val radix: PalettePreset get() = PalettePreset(
        id = "radix",
        label = S.s035,
        provenance = "radix-ui.com/colors",
        surface = Color(0xFF111111),
        accent = Color(0xFF29A383),
        text = Color(0xFFEEEEEE),
    )
    val carbon: PalettePreset get() = PalettePreset(
        id = "carbon",
        label = S.s032,
        provenance = "carbondesignsystem.com",
        surface = Color(0xFF161616),
        accent = Color(0xFF4589FF),
        text = Color(0xFFF4F4F4),
    )
    val nord: PalettePreset get() = PalettePreset(
        id = "nord",
        label = S.s034,
        provenance = "nordtheme.com",
        surface = Color(0xFF2E3440),
        accent = Color(0xFF88C0D0),
        text = Color(0xFFECEFF4),
    )
    val catppuccin: PalettePreset get() = PalettePreset(
        id = "catppuccin",
        label = S.s033,
        provenance = "catppuccin.com",
        surface = Color(0xFF1E1E2E),
        accent = Color(0xFFCBA6F7),
        text = Color(0xFFCDD6F4),
    )

    /**
     * Solarized is listed but refused: its body text clears 4.5:1, its secondary text does not,
     * and 11sp Arabic needs the full floor (DESIGN.md §15.2).
     */
    val solarized: PalettePreset get() = PalettePreset(
        id = "solarized",
        label = S.s036,
        provenance = "ethanschoonover.com",
        surface = Color(0xFF002B36),
        accent = Color(0xFF2AA198),
        text = Color(0xFF93A1A1),
    )

    val presets: List<PalettePreset> get() = listOf(auto, radix, carbon, nord, catppuccin, solarized)

    fun preset(id: String): PalettePreset = presets.firstOrNull { it.id == id } ?: auto

    /** The value the Settings row shows for a stored palette id. */
    fun label(id: String): String = if (id == CUSTOM) S.s229 else preset(id).label

    fun scheme(id: String, customAccent: Color): ColorScheme =
        if (id == CUSTOM) custom(customAccent)
        else preset(id).let { schemeFrom(it.surface, it.accent, it.text) }

    /**
     * DESIGN.md §15.4: hue as given, chroma clamped to 0.30-0.58, and the tone pushed until one
     * of the two inks clears 4.5:1 on the accent. The surface stays neutral.
     */
    fun custom(accent: Color): ColorScheme {
        val hsl = rgbToHsl(accent)
        // HSL saturation, not HCT chroma: the clamp keeps a picked colour recognisable while
        // refusing the toy-neon end.
        val saturation = hsl[1].coerceIn(0.25f, 0.80f)
        var lightness = hsl[2].coerceIn(0.08f, 0.88f)
        var derived = hslToRgb(hsl[0], saturation, lightness)
        var guard = 0
        while (Contrast.ratio(Contrast.readableOn(derived), derived) < 4.5 && guard < 40) {
            lightness += if (Contrast.luminance(derived) > 0.18) -0.02f else 0.02f
            lightness = lightness.coerceIn(0.05f, 0.95f)
            derived = hslToRgb(hsl[0], saturation, lightness)
            guard++
        }
        return schemeFrom(neutralSurface, derived, neutralText)
    }

    /** Every role the app draws, from three anchors. */
    fun schemeFrom(surface: Color, accent: Color, text: Color): ColorScheme {
        val black = Color(0xFF000000)
        val white = Color(0xFFFFFFFF)
        val onAccent = Contrast.readableOn(accent)
        return darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = lerp(accent, surface, 0.80f),
            onPrimaryContainer = lerp(accent, text, 0.70f),
            inversePrimary = lerp(accent, text, 0.55f),
            secondary = lerp(accent, text, 0.62f),
            onSecondary = Contrast.readableOn(lerp(accent, text, 0.62f)),
            secondaryContainer = lerp(accent, surface, 0.88f),
            onSecondaryContainer = lerp(accent, text, 0.78f),
            tertiary = lerp(accent, text, 0.45f),
            onTertiary = Contrast.readableOn(lerp(accent, text, 0.45f)),
            tertiaryContainer = lerp(accent, surface, 0.90f),
            onTertiaryContainer = lerp(accent, text, 0.82f),
            background = surface,
            onBackground = text,
            surface = surface,
            onSurface = text,
            surfaceVariant = lerp(surface, white, 0.07f),
            onSurfaceVariant = lerp(text, surface, 0.30f),
            surfaceContainerLowest = lerp(surface, black, 0.30f),
            surfaceContainerLow = lerp(surface, white, 0.02f),
            surfaceContainer = lerp(surface, white, 0.04f),
            surfaceContainerHigh = lerp(surface, white, 0.07f),
            surfaceContainerHighest = lerp(surface, white, 0.11f),
            surfaceTint = accent,
            outline = lerp(text, surface, 0.42f),
            outlineVariant = lerp(text, surface, 0.76f),
            error = Color(0xFFFFB4AB),
            onError = Color(0xFF690005),
            errorContainer = Color(0xFF93000A),
            onErrorContainer = Color(0xFFFFDAD6),
            scrim = black,
        )
    }

    /** The four measurements the palette screens print, in the mockups' order. */
    fun readouts(scheme: ColorScheme): List<Readout> = listOf(
        Readout(
            S.s133,
            Contrast.ratio(scheme.onSurface, scheme.surface),
            4.5,
            pair = hex(scheme.onSurface) + " / " + hex(scheme.surface),
        ),
        Readout(
            S.s134,
            Contrast.ratio(scheme.onPrimary, scheme.primary),
            4.5,
            pair = hex(scheme.onPrimary) + " / " + hex(scheme.primary),
        ),
        Readout(S.s113, Contrast.ratio(scheme.onSurfaceVariant, scheme.surface), 3.0),
        Readout(S.s167, Contrast.ratio(scheme.outline, scheme.surface), 3.0),
    )

    /**
     * The full gate: the four readouts the screens print, plus secondary text, which is drawn at
     * 11sp and so needs 4.5:1 rather than the large-type floor.
     */
    fun checks(scheme: ColorScheme): List<Readout> = readouts(scheme) + Readout(
        label = S.s132,
        ratio = Contrast.ratio(scheme.onSurfaceVariant, scheme.surface),
        needs = 4.5,
        pair = hex(scheme.onSurfaceVariant) + " / " + hex(scheme.surface),
    )

    fun passes(scheme: ColorScheme): Boolean = checks(scheme).all { it.pass }

    /** `#29A383`, the way the custom screen prints a colour. */
    fun hex(color: Color): String = String.format(
        java.util.Locale.ROOT,
        "#%02X%02X%02X",
        (color.red * 255f + 0.5f).toInt(),
        (color.green * 255f + 0.5f).toInt(),
        (color.blue * 255f + 0.5f).toInt(),
    )

    /** An Arabic name for a colour, so the custom screen is not a hex code alone. */
    fun name(color: Color): String {
        val hsl = rgbToHsl(color)
        val hue = hsl[0]
        val base = when {
            hue < 15f || hue >= 345f -> S.s041
            hue < 45f -> S.s141
            hue < 70f -> S.s044
            hue < 140f -> S.s042
            hue < 175f -> S.s263
            hue < 200f -> S.s197
            hue < 260f -> S.s043
            hue < 300f -> S.s144
            else -> S.s259
        }
        val tone = when {
            hsl[2] < 0.45f -> S.s191
            hsl[2] > 0.68f -> S.s194
            else -> ""
        }
        return if (tone.isEmpty()) base else "$base $tone"
    }

    /** The hue rail: nine stops, the mockup's gradient, mirrored only by the thumb. */
    val rail: List<Color> = listOf(
        Color(0xFFFF5C5C),
        Color(0xFFFFB25C),
        Color(0xFFF2E85C),
        Color(0xFF5CE07A),
        Color(0xFF5CD8E0),
        Color(0xFF5C8CFF),
        Color(0xFFA55CFF),
        Color(0xFFFF5CB8),
        Color(0xFFFF5C5C),
    )

    /** The accent for a rail position, 0 at the start edge and 1 at the end. */
    fun accentAt(fraction: Float): Color {
        val hue = fraction.coerceIn(0f, 1f) * 360f
        return hslToRgb(hue, 0.52f, 0.44f)
    }

    /** The rail position that shows [color], so opening the screen lands on the saved accent. */
    fun fractionOf(color: Color): Float = (rgbToHsl(color)[0] / 360f).coerceIn(0f, 1f)

    private fun rgbToHsl(color: Color): FloatArray {
        val r = color.red
        val g = color.green
        val b = color.blue
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val l = (max + min) / 2f
        if (max == min) return floatArrayOf(0f, 0f, l)
        val d = max - min
        val s = if (l > 0.5f) d / (2f - max - min) else d / (max + min)
        val h = when (max) {
            r -> ((g - b) / d + if (g < b) 6f else 0f) * 60f
            g -> ((b - r) / d + 2f) * 60f
            else -> ((r - g) / d + 4f) * 60f
        }
        return floatArrayOf(h, s, l)
    }

    private fun hslToRgb(hue: Float, saturation: Float, lightness: Float): Color {
        val h = ((hue % 360f) + 360f) % 360f / 360f
        val s = saturation.coerceIn(0f, 1f)
        val l = lightness.coerceIn(0f, 1f)
        if (s == 0f) return Color(l, l, l)
        val q = if (l < 0.5f) l * (1f + s) else l + s - l * s
        val p = 2f * l - q
        fun channel(t: Float): Float {
            var value = t
            if (value < 0f) value += 1f
            if (value > 1f) value -= 1f
            return when {
                value < 1f / 6f -> p + (q - p) * 6f * value
                value < 1f / 2f -> q
                value < 2f / 3f -> p + (q - p) * (2f / 3f - value) * 6f
                else -> p
            }
        }
        return Color(channel(h + 1f / 3f), channel(h), channel(h - 1f / 3f))
    }
}
