package com.xnotes.core.tools

import com.xnotes.core.geometry.Pt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EraserSpeedTest {
    private fun sweep(speed: EraserSpeed, dpPerFrame: Double, frames: Int) {
        for (i in 0..frames) speed.move(Pt(i * dpPerFrame, 0.0), i * 8_000_000L)
    }

    @Test fun slowMovementKeepsBaseSize() {
        val speed = EraserSpeed()
        sweep(speed, 2.0, 60)
        assertEquals(1.0, speed.factor, 1e-9)
    }

    @Test fun fastMovementGrowsButRespectsMaximum() {
        val speed = EraserSpeed()
        sweep(speed, 40.0, 60)
        assertTrue(speed.factor > 3.5)
        assertTrue(speed.factor <= EraserSpeed.MAX_GROWTH)
    }

    @Test fun sameFrameSamplesAreIgnored() {
        val speed = EraserSpeed()
        speed.move(Pt(0.0, 0.0), 0L)
        speed.move(Pt(10.0, 0.0), 1_000L)
        assertEquals(1.0, speed.factor, 1e-9)
    }

    @Test fun resetRestoresBaseSize() {
        val speed = EraserSpeed()
        sweep(speed, 40.0, 60)
        speed.reset()
        assertEquals(1.0, speed.factor, 1e-9)
    }
}
