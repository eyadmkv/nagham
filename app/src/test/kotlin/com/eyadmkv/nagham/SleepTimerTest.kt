package com.eyadmkv.nagham

import com.eyadmkv.nagham.playback.SleepTimer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SleepTimerTest {

    @Test
    fun aChoiceOfMinutesIsADeadline() {
        assertEquals(901_000L, SleepTimer.deadlineFor("15", 1_000L))
        assertEquals(1_800_000L, SleepTimer.deadlineFor("30", 0L))
    }

    @Test
    fun theEndOfAnAlbumIsNotADeadline() {
        assertNull(SleepTimer.deadlineFor("album", 0L))
    }

    @Test
    fun offHasNoDeadline() {
        assertNull(SleepTimer.deadlineFor(null, 0L))
        assertNull(SleepTimer.deadlineFor("off", 0L))
    }

    @Test
    fun remainingNeverGoesNegative() {
        assertEquals(60_000L, SleepTimer.remaining(61_000L, 1_000L))
        assertEquals(0L, SleepTimer.remaining(1_000L, 61_000L))
    }
}
