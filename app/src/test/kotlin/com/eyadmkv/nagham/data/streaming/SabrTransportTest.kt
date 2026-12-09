package com.eyadmkv.nagham.data.streaming

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class SabrTransportTest {

    @Test
    fun `a position at the start asks for the start`() {
        val clock = SabrByteClock(bitrateBps = 128_000L)
        assertThat(clock.startMsFor(0L)).isEqualTo(0L)
    }

    @Test
    fun `an unseen position is estimated early from the bitrate`() {
        // 128 kbps is 16 000 bytes a second, so 160 000 bytes is about ten seconds in.
        val clock = SabrByteClock(bitrateBps = 128_000L)
        val start = clock.startMsFor(160_000L)
        assertThat(start).isLessThan(10_000L)
        assertThat(start).isGreaterThan(8_000L)
    }

    @Test
    fun `a position inside a known chunk restarts exactly at that chunk`() {
        val clock = SabrByteClock(bitrateBps = 128_000L)
        clock.note(startRange = 0L, startMs = 0L)
        clock.note(startRange = 16_000L, startMs = 1_000L)
        assertThat(clock.startMsFor(20_000L)).isEqualTo(1_000L)
    }

    @Test
    fun `a known chunk wins over the bitrate estimate`() {
        // The estimate would say eight seconds; the chunk says the truth is three.
        val clock = SabrByteClock(bitrateBps = 128_000L)
        clock.note(startRange = 0L, startMs = 0L)
        clock.note(startRange = 160_000L, startMs = 3_000L)
        assertThat(clock.startMsFor(170_000L)).isEqualTo(3_000L)
    }

    @Test
    fun `a chunk with no time is ignored rather than guessed at`() {
        val clock = SabrByteClock(bitrateBps = 128_000L)
        clock.note(startRange = 160_000L, startMs = null)
        assertThat(clock.startMsFor(0L)).isEqualTo(0L)
    }

    @Test
    fun `an unknown bitrate still starts from the beginning`() {
        val clock = SabrByteClock(bitrateBps = 0L)
        assertThat(clock.startMsFor(900_000L)).isEqualTo(0L)
    }
}
