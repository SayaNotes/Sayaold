package com.xnotes.core.stroke

import kotlin.math.PI
import kotlin.math.hypot

/**
 * Sponka's adaptive 1-Euro stabilizer. Coordinates are content pixels, while trail and crossover
 * are expressed in dp and dp/second; [speedScale] converts content travel to dp.
 */
class StrokeStabilizer(strength: Double, crossover: Double, speedScale: Double) {
    private val trail = strength.coerceIn(0.0, 100.0) * TRAIL_PER_STRENGTH
    private val beta = speedScale / (2.0 * PI * trail.coerceAtLeast(1e-9))
    private val minCutoff = crossover.coerceAtLeast(0.0) / (2.0 * PI * trail.coerceAtLeast(1e-9))

    var x = 0.0
        private set
    var y = 0.0
        private set
    private var vx = 0.0
    private var vy = 0.0
    private var nibX = 0.0
    private var nibY = 0.0
    private var time = 0.0
    private var cutoff = minCutoff
    var moved = false
        private set
    private var filterStarted = false

    /** Compatibility entry point for tests and simple callers; drawing uses start/step directly. */
    fun filter(point: com.xnotes.core.geometry.Pt, timeMs: Long): com.xnotes.core.geometry.Pt {
        if (trail <= 0.0 || minCutoff <= 0.0) return point
        if (!filterStarted) {
            start(point.x, point.y, timeMs.toDouble())
            filterStarted = true
        } else {
            step(point.x, point.y, timeMs.toDouble())
        }
        return com.xnotes.core.geometry.Pt(x, y)
    }

    fun start(x: Double, y: Double, t: Double) {
        this.x = x
        this.y = y
        vx = 0.0
        vy = 0.0
        nibX = x
        nibY = y
        time = t
        cutoff = minCutoff
        moved = false
        filterStarted = true
    }

    fun step(px: Double, py: Double, t: Double) {
        var dt = (t - time) / 1000.0
        if (!(dt > MIN_DT)) dt = FALLBACK_DT
        time = t
        val ad = alpha(dt, SPEED_CUTOFF)
        vx += ad * ((px - nibX) / dt - vx)
        vy += ad * ((py - nibY) / dt - vy)
        nibX = px
        nibY = py
        cutoff = minCutoff + beta * hypot(vx, vy)
        val a = alpha(dt, cutoff)
        x += a * (px - x)
        y += a * (py - y)
        moved = true
    }

    val tipTime: Double get() = time + 1000.0 / (2.0 * PI * cutoff)

    companion object {
        const val DEFAULT_TRAIL = 12.0
        const val DEFAULT_CROSSOVER = 2.0 * PI * 9.0
        private const val TRAIL_PER_STRENGTH = 0.24
        private const val SPEED_CUTOFF = 8.0
        private const val MIN_DT = 1e-4
        private const val FALLBACK_DT = 1e-3

        fun forStroke(on: Boolean, strength: Double, crossover: Double, speedScale: Double): StrokeStabilizer? =
            if (on && strength > 0.0 && crossover > 0.0 && speedScale > 0.0) {
                StrokeStabilizer(strength, crossover, speedScale)
            } else null

        private fun alpha(dt: Double, fc: Double): Double {
            val r = 2.0 * PI * fc * dt
            return r / (r + 1.0)
        }
    }
}
