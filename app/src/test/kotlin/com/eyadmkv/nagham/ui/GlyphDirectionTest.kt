package com.eyadmkv.nagham.ui

import com.eyadmkv.nagham.ui.components.Ic
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/**
 * Directional glyphs, in both directions. The skip pair pointed inward in English because the
 * glyph was bound to the side instead of the action, and no test noticed; this is the test that
 * notices. Same rule as the seek bar: what encodes direction follows the layout direction, and
 * nothing flips when the layout is LTR.
 */
class GlyphDirectionTest {

    @Test
    fun skipGlyphsPointOutwardInArabic() {
        assertThat(Ic.mirrors(Ic.skipBack, rtl = true)).isTrue()
        assertThat(Ic.mirrors(Ic.skipForward, rtl = true)).isTrue()
    }

    @Test
    fun nothingDirectionalFlipsInEnglish() {
        val all = listOf(
            Ic.skipBack, Ic.skipForward, Ic.share, Ic.arrowUpRight, Ic.rotateCcw,
            Ic.shuffle, Ic.repeat, Ic.heart, Ic.heartSolid, Ic.play, Ic.pause, Ic.grip,
        )
        all.forEach { assertThat(Ic.mirrors(it, rtl = false)).isFalse() }
    }

    @Test
    fun chevronsNameTheirJobNotTheirShape() {
        // "Back" is chevronRight in Arabic and chevronLeft in English.
        assertThat(Ic.mirrors(Ic.chevronRight, rtl = true)).isFalse()
        assertThat(Ic.mirrors(Ic.chevronRight, rtl = false)).isTrue()
        assertThat(Ic.mirrors(Ic.chevronLeft, rtl = true)).isFalse()
        assertThat(Ic.mirrors(Ic.chevronLeft, rtl = false)).isTrue()
    }

    @Test
    fun stateGlyphsNeverFlip() {
        listOf(Ic.shuffle, Ic.repeat, Ic.heart, Ic.heartSolid).forEach {
            assertThat(Ic.mirrors(it, rtl = true)).isFalse()
        }
    }
}
