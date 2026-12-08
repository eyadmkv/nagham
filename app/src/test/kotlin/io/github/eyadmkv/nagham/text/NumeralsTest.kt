package io.github.eyadmkv.nagham.text

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class NumeralsTest {

    @Test
    fun `arabic indic digits replace ascii digits only`() {
        assertThat(Numerals.toArabicIndic("0123456789")).isEqualTo("٠١٢٣٤٥٦٧٨٩")
        assertThat(Numerals.toArabicIndic("5:26")).isEqualTo("٥:٢٦")
        assertThat(Numerals.toArabicIndic("٢٤٧ أغنية")).isEqualTo("٢٤٧ أغنية")
        assertThat(Numerals.toArabicIndic("Nagham 3")).isEqualTo("Nagham ٣")
    }

    @Test
    fun `format uses arabic indic by default and latin on request`() {
        assertThat(Numerals.format(247)).isEqualTo("٢٤٧")
        assertThat(Numerals.format(247, arabicIndic = false)).isEqualTo("247")
    }

    @Test
    fun `duration under a minute keeps a zero minute`() {
        assertThat(Numerals.formatDuration(19_000L, arabicIndic = false)).isEqualTo("0:19")
        assertThat(Numerals.formatDuration(19_000L)).isEqualTo("٠:١٩")
    }

    @Test
    fun `duration rounds to the nearest second`() {
        assertThat(Numerals.formatDuration(326_000L, arabicIndic = false)).isEqualTo("5:26")
        assertThat(Numerals.formatDuration(326_499L, arabicIndic = false)).isEqualTo("5:26")
        assertThat(Numerals.formatDuration(326_500L, arabicIndic = false)).isEqualTo("5:27")
    }

    @Test
    fun `an hour or more gains the hour field`() {
        assertThat(Numerals.formatDuration(3_723_000L, arabicIndic = false)).isEqualTo("1:02:03")
        assertThat(Numerals.formatDuration(3_599_000L, arabicIndic = false)).isEqualTo("59:59")
    }

    @Test
    fun `elapsed and remaining always add up to the duration`() {
        val (elapsed, remaining) = Numerals.splitElapsedRemaining(
            durationMilliseconds = 326_000L,
            positionMilliseconds = 124_000L,
            arabicIndic = false,
        )
        assertThat(elapsed).isEqualTo("2:04")
        assertThat(remaining).isEqualTo("3:22")
        assertThat(seconds(elapsed) + seconds(remaining)).isEqualTo(seconds("5:26"))
    }

    @Test
    fun `a position past the end shows nothing remaining rather than a negative time`() {
        val (elapsed, remaining) = Numerals.splitElapsedRemaining(
            durationMilliseconds = 326_000L,
            positionMilliseconds = 400_000L,
            arabicIndic = false,
        )
        assertThat(elapsed).isEqualTo("5:26")
        assertThat(remaining).isEqualTo("0:00")
    }

    @Test
    fun `a negative position reads as zero`() {
        val (elapsed, remaining) = Numerals.splitElapsedRemaining(
            durationMilliseconds = 326_000L,
            positionMilliseconds = -5_000L,
            arabicIndic = false,
        )
        assertThat(elapsed).isEqualTo("0:00")
        assertThat(remaining).isEqualTo("5:26")
    }

    @Test
    fun `arabic indic reaches the progress line too`() {
        val (elapsed, remaining) = Numerals.splitElapsedRemaining(326_000L, 124_000L)
        assertThat(elapsed).isEqualTo("٢:٠٤")
        assertThat(remaining).isEqualTo("٣:٢٢")
    }

    private fun seconds(text: String): Int {
        val parts = text.split(":").map(String::toInt)
        return when (parts.size) {
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> error("not a time: $text")
        }
    }
}
