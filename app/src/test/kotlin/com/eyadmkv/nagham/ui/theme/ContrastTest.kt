package com.eyadmkv.nagham.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/**
 * The contrast gate from DESIGN.md: 4.5:1 for text, 3:1 for large type and outlines, on every
 * surface a colour is actually drawn against. A palette that fails here fails the build.
 */
@org.junit.runner.RunWith(org.robolectric.RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [34])
class ContrastTest {

    private fun luminance(color: Color): Double {
        fun channel(value: Float): Double {
            val v = value.toDouble()
            return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    private fun ratio(a: Color, b: Color): Double {
        val first = luminance(a)
        val second = luminance(b)
        return (maxOf(first, second) + 0.05) / (minOf(first, second) + 0.05)
    }

    private fun text(name: String, foreground: Color, background: Color) {
        val measured = ratio(foreground, background)
        assertTrue("$name is ${"%.2f".format(measured)}:1, needs 4.5", measured >= 4.5)
    }

    private fun graphic(name: String, foreground: Color, background: Color) {
        val measured = ratio(foreground, background)
        assertTrue("$name is ${"%.2f".format(measured)}:1, needs 3.0", measured >= 3.0)
    }

    @Test
    fun warmSchemePassesOnEverySurfaceItIsDrawnOn() {
        val containers = listOf(Warm.surface, Warm.surfaceContainerLow, Warm.surfaceContainer)
        containers.forEach { text("onSurface", Warm.onSurface, it) }
        containers.forEach { text("onSurfaceVariant", Warm.onSurfaceVariant, it) }
        text("onPrimary", Warm.onPrimary, Warm.primary)
        text("onTertiary", Warm.onTertiary, Warm.tertiary)
        graphic("primary", Warm.primary, Warm.surface)
        graphic("outline", Warm.outline, Warm.surface)
        // Dividers are hairline separators, not information: WCAG 1.4.11 exempts purely
        // decorative marks, and the mockups' dividers are deliberately quiet. They still have
        // to be visible, so they get a floor rather than the 3:1 outline gate.
        val divider = ratio(Warm.outlineVariant, Warm.surfaceContainer)
        assertTrue("divider is ${"%.2f".format(divider)}:1, needs 1.5 to be visible", divider >= 1.5)
    }

    @Test
    fun coolSchemePassesOnEverySurfaceItIsDrawnOn() {
        val containers = listOf(Cool.surface, Cool.surfaceContainer)
        containers.forEach { text("onSurface", Cool.onSurface, it) }
        containers.forEach { text("onSurfaceVariant", Cool.onSurfaceVariant, it) }
        text("onPrimary", Cool.onPrimary, Cool.primary)
        graphic("primary", Cool.primary, Cool.surface)
    }
    @Test
    fun saturatedBlueArtworkKeepsForegroundTextAndControlsReadable() {
        // The scheme NaghamTheme actually builds from a cover, not an adapter nothing calls.
        val blue = 0xFF0000FF.toInt()
        listOf(true, false).forEach { dark ->
            val scheme = materialArtworkScheme(blue, dark)
            val label = if (dark) "dark" else "light"
            assertTrue("preserve a blue accent", scheme.primary.blue > scheme.primary.red)
            listOf(scheme.surface, scheme.surfaceContainer, scheme.surfaceContainerHigh).forEachIndexed { index, surface ->
                text("$label primary text / surface $index", scheme.primary, surface)
                graphic("$label primary control / surface $index", scheme.primary, surface)
                text("$label surface text / surface $index", scheme.onSurface, surface)
                text("$label secondary text / surface $index", scheme.onSurfaceVariant, surface)
                val selected = scheme.primary.copy(alpha = 0.18f).compositeOver(surface)
                text("$label selected chip text / surface $index", scheme.primary, selected)
            }
            text("$label filled button label", scheme.onPrimary, scheme.primary)
        }
    }
}
