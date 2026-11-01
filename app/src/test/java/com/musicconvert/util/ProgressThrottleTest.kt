package com.musicconvert.util

import org.junit.Assert.*
import org.junit.Test

class ProgressThrottleTest {
    @Test fun rapidProgressDoesNotFloodUiButCompletionIsDelivered() {
        val throttle = ProgressThrottle()
        assertTrue(throttle.shouldReport(0f, 0))
        for (i in 1..99) assertFalse(throttle.shouldReport(i / 100f, i * 100_000L))
        assertTrue(throttle.shouldReport(1f, 10_000_000L))
        assertFalse(throttle.shouldReport(1f, 200_000_000L))
    }

    @Test fun normalUpdatesAreSpacedAndNeverMoveBackwards() {
        val throttle = ProgressThrottle()
        assertTrue(throttle.shouldReport(.1f, 0))
        assertFalse(throttle.shouldReport(.2f, 99_000_000L))
        assertTrue(throttle.shouldReport(.2f, 100_000_000L))
        assertFalse(throttle.shouldReport(.1f, 300_000_000L))
        assertTrue(throttle.shouldReport(.5f, 400_000_000L))
    }
}
