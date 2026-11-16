package com.xnotes.canvas

import org.junit.Assert.assertEquals
import org.junit.Test

class LaserTrailTimingTest {
    @Test fun selectedDurationStartsAtPenUpWithoutAnIdleDelay() {
        assertEquals(7_000L, LaserTrailTiming.fadeAt(4_000L, 3_000L))
        assertEquals(9_500L, LaserTrailTiming.fadeAt(4_500L, 5_000L))
    }

    @Test fun trailStaysVisibleUntilItsFadeTimeThenFadesMonotonically() {
        assertEquals(1.0, LaserTrailTiming.alpha(2_999L, 3_000L, 250L), 0.0)
        assertEquals(1.0, LaserTrailTiming.alpha(3_000L, 3_000L, 250L), 0.0)
        assertEquals(0.5, LaserTrailTiming.alpha(3_125L, 3_000L, 250L), 0.0)
        assertEquals(0.0, LaserTrailTiming.alpha(3_250L, 3_000L, 250L), 0.0)
    }
}
