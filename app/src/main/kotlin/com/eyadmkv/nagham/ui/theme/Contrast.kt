package com.eyadmkv.nagham.ui.theme

import androidx.compose.ui.graphics.Color
import kotlin.math.pow

/**
 * WCAG 2.2 relative luminance and contrast ratio (DESIGN.md §15.4). Computed in doubles and
 * never rounded: 4.49:1 is a failure, so a palette cannot pass on a rounded number.
 */
object Contrast {

    /** Near-black and near-white, the two inks a palette may put on an accent. */
    val ink = Color(0xFF0B0B0B)
    val paper = Color(0xFFF7F7F7)

    fun luminance(color: Color): Double {
        fun channel(value: Float): Double {
            val v = value.toDouble()
            return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    fun ratio(a: Color, b: Color): Double {
        val first = luminance(a)
        val second = luminance(b)
        return (maxOf(first, second) + 0.05) / (minOf(first, second) + 0.05)
    }

    /** Whichever ink reads better on [background]. */
    fun readableOn(background: Color): Color =
        if (ratio(ink, background) >= ratio(paper, background)) ink else paper

    /** `16.3:1`, the shape the palette screens print. */
    fun format(ratio: Double): String =
        String.format(java.util.Locale.ROOT, "%.1f:1", ratio)
}
