package com.eyadmkv.nagham.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.eyadmkv.nagham.ui.theme.materialArtworkScheme
import org.junit.Test
import java.io.File
import java.util.Locale

/**
 * Writes the Material You role values a set of sleeves produce, so the conformance harness can
 * build its mockups in this scheme without re-deriving the palette itself.
 *
 * The output is app/build/reports/artwork-schemes.json, uploaded with the test reports, and it is
 * also printed so a local run can be read without opening the file. Add a sleeve to [SLEEVES] to
 * have it appear there.
 */
class ArtworkSchemeDumpTest {

    @Test
    fun dumpSchemeRoles() {
        val out = StringBuilder()
        out.append("{\n")
        out.append("  \"source\": \"materialArtworkScheme(seed, dark) in ui/theme/MaterialArtworkScheme.kt\",\n")
        out.append("  \"note\": \"Hex without alpha. The seed is the cover colour the scheme is built from; a real cover reaches it through QuantizerCelebi + Score.\",\n")
        out.append("  \"sleeves\": [\n")
        SLEEVES.entries.forEachIndexed { index, (name, argb) ->
            out.append("    {\n")
            out.append("      \"name\": \"").append(name).append("\",\n")
            out.append("      \"seed\": \"").append(hex(argb)).append("\",\n")
            out.append("      \"dark\": ").append(roles(materialArtworkScheme(argb, true))).append(",\n")
            out.append("      \"light\": ").append(roles(materialArtworkScheme(argb, false))).append("\n")
            out.append("    }")
            if (index != SLEEVES.size - 1) out.append(',')
            out.append('\n')
        }
        out.append("  ]\n}\n")

        val file = File("build/reports/artwork-schemes.json")
        file.parentFile?.mkdirs()
        file.writeText(out.toString())
        println(out)
    }

    private fun roles(scheme: ColorScheme): String {
        val values = listOf(
            "primary" to scheme.primary,
            "onPrimary" to scheme.onPrimary,
            "primaryContainer" to scheme.primaryContainer,
            "onPrimaryContainer" to scheme.onPrimaryContainer,
            "inversePrimary" to scheme.inversePrimary,
            "secondary" to scheme.secondary,
            "onSecondary" to scheme.onSecondary,
            "secondaryContainer" to scheme.secondaryContainer,
            "onSecondaryContainer" to scheme.onSecondaryContainer,
            "tertiary" to scheme.tertiary,
            "onTertiary" to scheme.onTertiary,
            "tertiaryContainer" to scheme.tertiaryContainer,
            "onTertiaryContainer" to scheme.onTertiaryContainer,
            "background" to scheme.background,
            "onBackground" to scheme.onBackground,
            "surface" to scheme.surface,
            "onSurface" to scheme.onSurface,
            "surfaceVariant" to scheme.surfaceVariant,
            "onSurfaceVariant" to scheme.onSurfaceVariant,
            "surfaceTint" to scheme.surfaceTint,
            "surfaceDim" to scheme.surfaceDim,
            "surfaceBright" to scheme.surfaceBright,
            "surfaceContainerLowest" to scheme.surfaceContainerLowest,
            "surfaceContainerLow" to scheme.surfaceContainerLow,
            "surfaceContainer" to scheme.surfaceContainer,
            "surfaceContainerHigh" to scheme.surfaceContainerHigh,
            "surfaceContainerHighest" to scheme.surfaceContainerHighest,
            "inverseSurface" to scheme.inverseSurface,
            "inverseOnSurface" to scheme.inverseOnSurface,
            "outline" to scheme.outline,
            "outlineVariant" to scheme.outlineVariant,
            "error" to scheme.error,
            "onError" to scheme.onError,
            "errorContainer" to scheme.errorContainer,
            "onErrorContainer" to scheme.onErrorContainer,
            "scrim" to scheme.scrim,
        )
        return buildString {
            append('{')
            values.forEachIndexed { index, (name, color) ->
                append('"').append(name).append("\": \"").append(hex(color.toArgb())).append('"')
                if (index != values.size - 1) append(", ")
            }
            append('}')
        }
    }

    private fun hex(color: Color): String = hex(color.toArgb())

    private fun hex(argb: Int): String = String.format(Locale.ROOT, "#%06X", argb and 0xFFFFFF)

    private companion object {
        /** The sleeves the screenshot set draws, so the two agree. */
        val SLEEVES = linkedMapOf(
            "cool" to 0xFF20295C.toInt(),
            "warm" to 0xFF783629.toInt(),
            "grey" to 0xFF4A4A4A.toInt(),
            "saturated-blue" to 0xFF0000FF.toInt(),
        )
    }
}
