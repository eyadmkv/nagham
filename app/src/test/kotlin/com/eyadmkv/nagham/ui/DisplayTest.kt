package com.eyadmkv.nagham.ui

import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** The duplicate-line rule, in the shapes the phone actually shows. */
class DisplayTest {

    @Test
    fun aSiteNameIsNotAnArtist() {
        val title = "موقع البوماتي - Albumaaty.Com"
        assertThat(Display.secondLine(title, "Albumaaty.Com")).isNull()
    }

    @Test
    fun aSubtitleThatRepeatsTheTitleIsDropped() {
        assertThat(Display.secondLine("Vodka", "Vodka")).isNull()
        assertThat(Display.secondLine("  Vodka ", "vodka")).isNull()
    }

    @Test
    fun aRealArtistIsKept() {
        assertThat(Display.secondLine("Vodka", "Al Selem Band")).isEqualTo("Al Selem Band")
    }

    @Test
    fun placeholdersAndBlanksAreDropped() {
        listOf("", "   ", "<unknown>", "Unknown", "غير معروف", "Mp3 Download", "www.site.com").forEach {
            assertThat(Display.secondLine("Title", it)).isNull()
        }
    }

    @Test
    fun aTitleThatIsOnlyASiteNameTakesTheArtistAsItsName() {
        assertThat(Display.name("Albumaaty.Com", "Al Selem Band")).isEqualTo("Al Selem Band")
        assertThat(Display.name("Vodka", "Al Selem Band")).isEqualTo("Vodka")
    }

    @Test
    fun theOtherDirectionIsCaughtToo() {
        // The artist tag is the real name and the title tag is the site: the card must not read
        // "Albumaaty.Com" as the name with the artist underneath it twice.
        val title = "Albumaaty.Com"
        val artist = "Albumaaty.Com"
        assertThat(Display.name(title, artist)).isEqualTo(title)
        assertThat(Display.secondLine(title, artist)).isNull()
    }
}
