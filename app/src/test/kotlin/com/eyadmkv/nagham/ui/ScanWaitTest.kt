package com.eyadmkv.nagham.ui

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A create request waits for a scan before it validates the ids it was handed. The state it reads
 * is conflated, so these cover the attempts that settle before Compose processes them.
 */
class ScanWaitTest {

    @Test
    fun waitsWhileNoAttemptHasSettled() {
        assertEquals(ScanWait.Wait, scanWait(attemptsSince = 0, scanned = false))
        // A library already scanned when the request starts is created at once, not waited on.
        assertEquals(ScanWait.Wait, scanWait(attemptsSince = 0, scanned = true))
    }

    @Test
    fun createsWhenTheAwaitedScanSucceeded() {
        assertEquals(ScanWait.Create, scanWait(attemptsSince = 1, scanned = true))
    }

    @Test
    fun stopsWaitingWhenTheAwaitedScanFailed() {
        assertEquals(ScanWait.Retry, scanWait(attemptsSince = 1, scanned = false))
    }

    @Test
    fun asksForAnotherTapWhenAFailedScanIsFollowedByASuccessfulOne() {
        // Both attempts settle before the effect runs: the success belongs to a scan the request
        // was not waiting on, so it must not create on the user's behalf.
        assertEquals(ScanWait.Retry, scanWait(attemptsSince = 2, scanned = true))
        assertEquals(ScanWait.Retry, scanWait(attemptsSince = 3, scanned = true))
        assertEquals(ScanWait.Retry, scanWait(attemptsSince = 2, scanned = false))
    }
}
