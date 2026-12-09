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

    @Test
    fun aMachineNameIsNotATitle() {
        // The tag-less file that showed "1a014366658c" as a song on the player.
        assertThat(Display.name("1a014366658c", "\u0645\u0632\u064a\u0643\u0627 \u0648\u062e\u0648\u0641 HD"))
            .isEqualTo("\u0645\u0632\u064a\u0643\u0627 \u0648\u062e\u0648\u0641 HD")
        // And the artist it fell back to is not then printed under itself.
        assertThat(Display.secondLine("1a014366658c", "\u0645\u0632\u064a\u0643\u0627 \u0648\u062e\u0648\u0641 HD")).isNull()
    }

    @Test
    fun aShortWordlessTitleIsStillATitle() {
        assertThat(Display.name("7am", "Someone")).isEqualTo("7am")
        assertThat(Display.name("1985", "Someone")).isEqualTo("1985")
    }

    @Test
    fun aRecorderFileNameIsNotATitleEither() {
        // The other untagged shape in his library: "AUD-20261201-WA0083", artist <unknown>.
        assertThat(Display.readableName("AUD-20261201-WA0083", "<unknown>")).isNull()
        assertThat(Display.readableName("AUD-20261201-WA0083", "King Mounir lovers"))
            .isEqualTo("King Mounir lovers")
        assertThat(Display.readableName("\u0645\u062d\u0645\u062f \u0645\u0646\u064a\u0631", "King Mounir lovers"))
            .isEqualTo("\u0645\u062d\u0645\u062f \u0645\u0646\u064a\u0631")
    }
}
