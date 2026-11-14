package com.xnotes.core.stroke

import com.xnotes.core.geometry.Pt
import kotlin.math.PI
import kotlin.math.hypot

/**
 * Port of XNotes' official adaptive 1-Euro pen stabilizer (Casiez, Roussel and Vogel).
 *
 * The filter receives viewport-pixel coordinates. [devicePxPerDp] converts the official
 * dp-based strength and speed scale without making the feel depend on screen density or zoom.
 * Strength 0..100 maps to the official 0..24 dp trail range; crossover uses the official default.
 */
class StrokeStabilizer(strength: Double, private val crossoverDpPerSecond: Double, devicePxPerDp: Double) {
    private val level = strength.coerceIn(0.0, 100.0)
    private val trail = level * TRAIL_PER_STRENGTH
    private val speedScale = 1.0 / devicePxPerDp.coerceAtLeast(0.1)
    private val beta = speedScale / (2.0 * PI * trail.coerceAtLeast(1e-9))
    private val minCutoff = crossoverDpPerSecond.coerceAtLeast(0.0) / (2.0 * PI * trail.coerceAtLeast(1e-9))

    private var initialized = false
    private var x = 0.0
    private var y = 0.0
    private var vx = 0.0
    private var vy = 0.0
    private var nibX = 0.0
    private var nibY = 0.0
    private var time = 0.0
    private var cutoff = minCutoff

    fun filter(point: Pt, timeMs: Long): Pt {
        if (level <= 0.0 || trail <= 0.0 || crossoverDpPerSecond <= 0.0) return point
        val t = timeMs.toDouble()
        if (!initialized) {
            initialized = true
            x = point.x
            y = point.y
            nibX = point.x
            nibY = point.y
            time = t
            cutoff = minCutoff
            return point
        }

        var dt = (t - time) / 1000.0
        if (!(dt > MIN_DT)) dt = FALLBACK_DT
        time = t

        val derivativeAlpha = alpha(dt, SPEED_CUTOFF)
        vx += derivativeAlpha * ((point.x - nibX) / dt - vx)
        vy += derivativeAlpha * ((point.y - nibY) / dt - vy)
        nibX = point.x
        nibY = point.y

        cutoff = minCutoff + beta * hypot(vx, vy)
        val positionAlpha = alpha(dt, cutoff)
        x += positionAlpha * (point.x - x)
        y += positionAlpha * (point.y - y)
        return Pt(x, y)
    }

    private fun alpha(dt: Double, cutoffHz: Double): Double {
        val r = 2.0 * PI * cutoffHz
        return r * dt / (r * dt + 1.0)
    }

    companion object {
        private const val TRAIL_PER_STRENGTH = 0.24
        private const val DEFAULT_CROSSOVER = 2.0 * PI * 9.0
        private const val SPEED_CUTOFF = 8.0
        private const val MIN_DT = 1e-4
        private const val FALLBACK_DT = 1e-3
    }
}
