package com.eyadmkv.nagham.theme

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import com.eyadmkv.nagham.ui.theme.materialArtworkScheme
import com.eyadmkv.nagham.ui.theme.materialSeedOf
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Locale

/**
 * Writes the Material You role values a set of sleeves produce, so the conformance harness can
 * build its mockups in this scheme without re-deriving the palette itself.
 *
 * Two kinds of sleeve go in: four fixed colours, which exercise the derivation, and the real
 * cover the mockups use, which goes through the same decode-and-quantise path the app does, so
 * the values the harness draws with are the values the build produces.
 *
 * The output is app/build/reports/artwork-schemes.json, uploaded with the test reports, and it is
 * also printed so a local run can be read without opening the file.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ArtworkSchemeDumpTest {

    @Test
    fun dumpSchemeRoles() {
        val out = StringBuilder()
        out.append("{\n")
        out.append("  \"source\": \"materialArtworkScheme(seed, dark) in ui/theme/MaterialArtworkScheme.kt\",\n")
        out.append("  \"note\": \"Hex without alpha. The seed is the cover colour the scheme is built from; a real cover reaches it through QuantizerCelebi + Score.\",\n")
        out.append("  \"sleeves\": [\n")
        val sleeves = fixtureSleeves() + listOf(mockupSleeve())
        sleeves.forEachIndexed { index, sleeve ->
            out.append("    {\n")
            out.append("      \"name\": \"").append(sleeve.name).append("\",\n")
            out.append("      \"source\": \"").append(sleeve.source).append("\",\n")
            out.append("      \"seed\": \"").append(hex(sleeve.seed)).append("\",\n")
            out.append("      \"dark\": ").append(roles(materialArtworkScheme(sleeve.seed, true))).append(",\n")
            out.append("      \"light\": ").append(roles(materialArtworkScheme(sleeve.seed, false))).append("\n")
            out.append("    }")
            if (index != sleeves.size - 1) out.append(',')
            out.append('\n')
        }
        out.append("  ]\n}\n")

        val file = File("build/reports/artwork-schemes.json")
        file.parentFile?.mkdirs()
        file.writeText(out.toString())
        println(out)
    }

    private data class Sleeve(val name: String, val seed: Int, val source: String)

    private fun fixtureSleeves() = FIXTURES.map { (name, argb) ->
        Sleeve(name, argb, "fixture colour")
    }

    /**
     * The mockups' own cover, decoded and quantised exactly as the app does it: scaled to
     * [COVER_PX] on the long edge, then QuantizerCelebi and Score pick the seed.
     */
    private fun mockupSleeve(): Sleeve {
        val file = File(MOCKUP_COVER)
        assertTrue("missing mockup cover at " + file.absolutePath, file.isFile)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (longest / (sample * 2) >= COVER_PX) sample *= 2
        val decoded = BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample },
        )
        val scale = COVER_PX.toFloat() / maxOf(decoded.width, decoded.height)
        val scaled = if (scale >= 1f) {
            decoded
        } else {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        }
        val seed = materialSeedOf(scaled.asImageBitmap()) ?: error("the mockup cover produced no seed")
        return Sleeve("lekhfa", seed, "mockups/art/lekhfa.jpg, decoded at " + COVER_PX + "px and quantised")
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
        /** Matches the app's PALETTE_PX: the size the artwork is read at for a palette. */
        const val COVER_PX = 128

        /** Unit tests run from the app module, so the repo root is one level up. */
        const val MOCKUP_COVER = "../mockups/art/lekhfa.jpg"

        /** The colours the screenshot set draws, so the two agree. */
        val FIXTURES = linkedMapOf(
            "cool" to 0xFF20295C.toInt(),
            "warm" to 0xFF783629.toInt(),
            "grey" to 0xFF4A4A4A.toInt(),
            "saturated-blue" to 0xFF0000FF.toInt(),
        )
    }
}
