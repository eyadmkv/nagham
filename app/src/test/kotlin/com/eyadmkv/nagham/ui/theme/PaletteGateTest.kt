package com.eyadmkv.nagham.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The palette gate (DESIGN.md §15.4): every shipped preset clears 4.5:1 for small text, 3:1 for
 * large type, and 3:1 for outlines; a palette under a floor is refused, not accepted with a
 * warning. The custom derivation has to land on a passing palette for any hue it can be given.
 */
class PaletteGateTest {

    @Test
    fun everyShippedPresetClearsTheGate() {
        Palettes.presets.filter { it.id != "solarized" }.forEach { preset ->
            val scheme = Palettes.schemeFrom(preset.surface, preset.accent, preset.text)
            Palettes.readouts(scheme).forEach { readout ->
                assertTrue(
                    "${preset.id} ${readout.label} is ${Contrast.format(readout.ratio)}, needs ${readout.needs}",
                    readout.pass,
                )
            }
        }
    }

    @Test
    fun solarizedIsListedButRefused() {
        val scheme = Palettes.schemeFrom(Palettes.solarized.surface, Palettes.solarized.accent, Palettes.solarized.text)
        assertTrue("Solarized should be refused", !Palettes.passes(scheme))
    }

    @Test
    fun aDimTextColourIsRefusedWithItsNumbers() {
        // The mockup's rejected example: #6E6E6E text on #161616 measures 3.1:1.
        val scheme = Palettes.schemeFrom(Color(0xFF161616), Color(0xFF6E6E6E), Color(0xFF6E6E6E))
        val surfaceText = Palettes.readouts(scheme).first()
        assertTrue(surfaceText.label == "النص على السطح")
        assertTrue("measured ${Contrast.format(surfaceText.ratio)}", surfaceText.ratio < 4.5)
        assertTrue(!Palettes.passes(scheme))
    }

    @Test
    fun customPalettePassesForEveryHue() {
        for (step in 0 until 72) {
            val hue = step * 5f
            val accent = Palettes.accentAt(hue / 360f)
            val scheme = Palettes.custom(accent)
            Palettes.readouts(scheme).forEach { readout ->
                assertTrue(
                    "hue $hue ${readout.label} is ${Contrast.format(readout.ratio)}, needs ${readout.needs}",
                    readout.pass,
                )
            }
        }
    }

    @Test
    fun customPaletteKeepsTheSurfaceNeutral() {
        val scheme = Palettes.custom(Color(0xFFFF0000))
        assertTrue(scheme.surface == Palettes.neutralSurface)
        assertTrue(scheme.onSurface == Palettes.neutralText)
    }

    @Test
    fun theRailRoundTripsToTheSavedAccent() {
        val accent = Palettes.accentAt(0.42f)
        val back = Palettes.fractionOf(accent)
        assertTrue("came back at $back", kotlin.math.abs(back - 0.42f) < 0.02f)
    }
}
