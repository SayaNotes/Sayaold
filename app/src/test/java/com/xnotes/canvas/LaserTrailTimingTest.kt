package com.xnotes.canvas

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LaserTrailTimingTest {
    @Test fun fadeDurationAdaptsToTheSelectedLifetime() {
        assertEquals(1_000L, LaserTrailTiming.fadeDurationMs(3_000L, 1_500L))
        assertEquals(1_500L, LaserTrailTiming.fadeDurationMs(5_000L, 1_500L))
        assertEquals(1_500L, LaserTrailTiming.fadeDurationMs(15_000L, 1_500L))
    }

    @Test fun selectedDurationIncludesTheFadeAndEndsAtTheExactDeadline() {
        val fadeDuration = LaserTrailTiming.fadeDurationMs(3_000L, 1_500L)
        val fadeAt = LaserTrailTiming.fadeAtMs(10_000L, 3_000L, fadeDuration)
        assertEquals(12_000L, fadeAt)
        assertEquals(1.0, LaserTrailTiming.alpha(11_999L, fadeAt, fadeDuration), 0.0)
        assertEquals(0.5, LaserTrailTiming.alpha(12_500L, fadeAt, fadeDuration), 0.0)
        assertTrue(LaserTrailTiming.expired(13_000L, fadeAt, fadeDuration))
        assertFalse(LaserTrailTiming.expired(12_999L, fadeAt, fadeDuration))
    }

    @Test fun trailStaysFullyVisibleUntilItsConfiguredFadeTime() {
        assertEquals(1.0, LaserTrailTiming.alpha(999L, 1000L, 1500L), 0.0)
        assertEquals(1.0, LaserTrailTiming.alpha(1000L, 1000L, 1500L), 0.0)
        assertFalse(LaserTrailTiming.expired(2499L, 1000L, 1500L))
    }

    @Test fun trailFadesMonotonicallyWithSmoothEaseInAndOut() {
        assertEquals(25.0 / 27.0, LaserTrailTiming.alpha(1250L, 1000L, 1500L), 1e-9)
        assertEquals(20.0 / 27.0, LaserTrailTiming.alpha(1500L, 1000L, 1500L), 1e-9)
        assertEquals(0.5, LaserTrailTiming.alpha(1750L, 1000L, 1500L), 1e-9)
        assertEquals(7.0 / 27.0, LaserTrailTiming.alpha(2000L, 1000L, 1500L), 1e-9)
        assertEquals(2.0 / 27.0, LaserTrailTiming.alpha(2250L, 1000L, 1500L), 1e-9)
        assertEquals(0.0, LaserTrailTiming.alpha(2500L, 1000L, 1500L), 0.0)
        assertTrue(LaserTrailTiming.expired(2500L, 1000L, 1500L))
    }

    @Test fun zeroLengthFadeExpiresImmediatelyAtTheFadeTime() {
        assertEquals(1.0, LaserTrailTiming.alpha(999L, 1000L, 0L), 0.0)
        assertEquals(0.0, LaserTrailTiming.alpha(1000L, 1000L, 0L), 0.0)
        assertTrue(LaserTrailTiming.expired(1000L, 1000L, 0L))
    }
}
