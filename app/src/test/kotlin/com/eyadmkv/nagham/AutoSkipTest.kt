package com.eyadmkv.nagham

import com.eyadmkv.nagham.data.streaming.StreamFailure
import com.eyadmkv.nagham.playback.AutoSkip
import org.junit.Assert.assertEquals
import org.junit.Test

class AutoSkipTest {

    private val gone = StreamFailure.Gone("deleted")
    private val offline = StreamFailure.Offline()

    @Test
    fun aTrackThatCannotPlayIsSkipped() {
        val auto = AutoSkip()
        assertEquals(
            AutoSkip.Decision.Skip,
            auto.onFailure(gone, repeatOne = false, playIntent = true, hasNext = true),
        )
    }

    @Test
    fun aNetworkFailureStopsInsteadOfWalkingTheQueue() {
        val auto = AutoSkip()
        assertEquals(
            AutoSkip.Decision.Stop,
            auto.onFailure(offline, repeatOne = false, playIntent = true, hasNext = true),
        )
        assertEquals(0, auto.skippedInARow)
    }

    @Test
    fun repeatOneStops() {
        val auto = AutoSkip()
        assertEquals(
            AutoSkip.Decision.Stop,
            auto.onFailure(gone, repeatOne = true, playIntent = true, hasNext = true),
        )
    }

    @Test
    fun noPlayIntentStops() {
        val auto = AutoSkip()
        assertEquals(
            AutoSkip.Decision.Stop,
            auto.onFailure(gone, repeatOne = false, playIntent = false, hasNext = true),
        )
    }

    @Test
    fun theLastItemStops() {
        val auto = AutoSkip()
        assertEquals(
            AutoSkip.Decision.Stop,
            auto.onFailure(gone, repeatOne = false, playIntent = true, hasNext = false),
        )
    }

    @Test
    fun threeSkipsInARowThenItGivesUp() {
        val auto = AutoSkip()
        repeat(3) {
            assertEquals(
                AutoSkip.Decision.Skip,
                auto.onFailure(gone, repeatOne = false, playIntent = true, hasNext = true),
            )
        }
        assertEquals(
            AutoSkip.Decision.Stop,
            auto.onFailure(gone, repeatOne = false, playIntent = true, hasNext = true),
        )
    }

    @Test
    fun thirtySecondsOfRealPlaybackRearmsTheBudget() {
        val auto = AutoSkip()
        repeat(3) {
            auto.onFailure(gone, repeatOne = false, playIntent = true, hasNext = true)
        }
        assertEquals(3, auto.skippedInARow)

        // Half a minute of playing, reported the way the player reports it.
        var position = 0L
        repeat(31) {
            position += 1_000L
            auto.onPosition(position, playing = true)
        }
        assertEquals(0, auto.skippedInARow)
        assertEquals(
            AutoSkip.Decision.Skip,
            auto.onFailure(gone, repeatOne = false, playIntent = true, hasNext = true),
        )
    }

    @Test
    fun aPausedPositionDoesNotRearm() {
        val auto = AutoSkip()
        repeat(3) {
            auto.onFailure(gone, repeatOne = false, playIntent = true, hasNext = true)
        }
        var position = 0L
        repeat(60) {
            position += 1_000L
            auto.onPosition(position, playing = false)
        }
        assertEquals(3, auto.skippedInARow)
    }
}
