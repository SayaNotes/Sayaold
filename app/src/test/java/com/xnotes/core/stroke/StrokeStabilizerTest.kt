package com.xnotes.core.stroke

import com.xnotes.core.geometry.Pt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StrokeStabilizerTest {
    @Test fun sponkaFilterExposesLiveTipTiming() {
        val filter = StrokeStabilizer(50.0, StrokeStabilizer.DEFAULT_CROSSOVER, 1.0)
        filter.start(0.0, 0.0, 0.0)
        filter.step(100.0, 0.0, 16.0)
        assertTrue("the filter should report that it has moved", filter.moved)
        assertTrue("the live tip timestamp should lead the filtered point", filter.tipTime > 16.0)
        assertTrue("the filtered point must not overshoot the nib", filter.x <= 100.0)
    }

    @Test fun disabledStabilizationLeavesInputUntouched() {
        val filter = StrokeStabilizer(0.0, 2.0 * Math.PI * 9.0, 1.0)
        val point = Pt(12.5, -7.25)
        assertEquals(point, filter.filter(point, 10L))
        val next = Pt(20.0, 3.0)
        assertEquals(next, filter.filter(next, 26L))
    }

    @Test fun normalEnabledStrengthAlsoReducesSlowHandJitter() {
        val filter = StrokeStabilizer(50.0, 2.0 * Math.PI * 9.0, 1.0)
        val points = (0..80).map { i ->
            val sign = if (i % 2 == 0) 1.0 else -1.0
            Pt(100.0 + sign * 6.0, 200.0 - sign * 4.0)
        }
        val filtered = points.mapIndexed { i, point -> filter.filter(point, i * 16L) }
        val rawError = points.drop(1).map { it.distanceTo(Pt(100.0, 200.0)) }.average()
        val filteredError = filtered.drop(1).map { it.distanceTo(Pt(100.0, 200.0)) }.average()
        assertTrue("default enabled strength should reduce hand jitter", filteredError < rawError * 0.5)
    }

    @Test fun crossoverChangesTheSpeedAtWhichTheFilterReleasesTheNib() {
        val points = (0..80).map { i ->
            val sign = if (i % 2 == 0) 1.0 else -1.0
            Pt(100.0 + sign * 6.0, 200.0 - sign * 4.0)
        }
        val lowCrossover = StrokeStabilizer(50.0, 18.85, 1.0)
        val highCrossover = StrokeStabilizer(50.0, 169.65, 1.0)
        val low = points.mapIndexed { i, point -> lowCrossover.filter(point, i * 16L) }
        val high = points.mapIndexed { i, point -> highCrossover.filter(point, i * 16L) }
        val lowError = low.drop(1).map { it.distanceTo(Pt(100.0, 200.0)) }.average()
        val highError = high.drop(1).map { it.distanceTo(Pt(100.0, 200.0)) }.average()
        assertTrue("a lower crossover should hold more smoothing at the same strength", lowError < highError)
    }

    @Test fun adaptiveFilterReleasesTheNibDuringFastStrokes() {
        val filter = StrokeStabilizer(50.0, 2.0 * Math.PI * 9.0, 1.0)
        var filtered = Pt(0.0, 0.0)
        for (i in 0..30) {
            filtered = filter.filter(Pt(i * 8.0, 0.0), i * 16L)
        }
        // At 500 px/s the adaptive cutoff should follow the moving nib without a long tail.
        assertTrue("fast strokes should stay within 24 px of the nib", 240.0 - filtered.x < 24.0)
        assertTrue("the filter must not overshoot the nib", filtered.x <= 240.0)
    }

    @Test fun strongStabilizationReducesSlowHandJitter() {
        val filter = StrokeStabilizer(100.0, 2.0 * Math.PI * 9.0, 1.0)
        val points = (0..80).map { i ->
            val sign = if (i % 2 == 0) 1.0 else -1.0
            Pt(100.0 + sign * 6.0, 200.0 - sign * 4.0)
        }
        val filtered = points.mapIndexed { i, point -> filter.filter(point, i * 16L) }
        val rawError = points.drop(1).map { it.distanceTo(Pt(100.0, 200.0)) }.average()
        val filteredError = filtered.drop(1).map { it.distanceTo(Pt(100.0, 200.0)) }.average()
        assertTrue("strong stabilization should reduce alternating hand tremor", filteredError < rawError * 0.65)
    }
}
