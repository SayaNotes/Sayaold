package com.xnotes.core.model

import com.xnotes.core.geometry.Geometry
import com.xnotes.core.geometry.Pt
import com.xnotes.core.stroke.Sample
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Cuts the centreline of a stroke at a lasso boundary and returns the portions outside it.
 * Boundary intersections are interpolated, so fragments end exactly at the lasso edge instead
 * of leaving a sample-sized remnant. The stroke's brush radius is included in the hit test.
 */
object LassoStrokeClipper {
    fun erase(stroke: Stroke, polygon: List<Pt>): List<Stroke> {
        if (polygon.size < 3) return listOf(stroke)
        val source = stroke.samples
        if (source.isEmpty()) return listOf(stroke)
        val radius = stroke.config.baseWidth / 2.0
        fun inside(p: Pt): Boolean {
            if (Geometry.pointInPolygon(polygon, p)) return true
            if (radius <= 0.0) return false
            for (i in polygon.indices) {
                if (Geometry.distancePointToSegment(p, polygon[i], polygon[(i + 1) % polygon.size]) <= radius) return true
            }
            return false
        }
        if (source.size == 1) return if (inside(Pt(source[0].x, source[0].y))) emptyList() else listOf(stroke)

        val runs = mutableListOf<MutableList<Sample>>()
        var active: MutableList<Sample>? = null
        var erased = false

        for (i in 0 until source.lastIndex) {
            val a = source[i]
            val b = source[i + 1]
            val cuts = intersections(a, b, polygon)
            for (j in 0 until cuts.lastIndex) {
                val t0 = cuts[j]
                val t1 = cuts[j + 1]
                if (t1 - t0 < EPS) continue
                val mid = interpolate(a, b, (t0 + t1) * 0.5)
                if (inside(Pt(mid.x, mid.y))) {
                    erased = true
                    active = null
                    continue
                }
                val start = interpolate(a, b, t0)
                val end = interpolate(a, b, t1)
                val run = active ?: mutableListOf<Sample>().also {
                    runs += it
                    active = it
                }
                appendDistinct(run, start)
                appendDistinct(run, end)
            }
        }
        if (!erased) return listOf(stroke)
        if (runs.isEmpty()) return emptyList()

        return runs.filter { it.isNotEmpty() }.map { samples ->
            Stroke(
                stroke.tool,
                stroke.config,
                samples,
                stroke.speedScale,
                stroke.straight,
                stroke.smoothScale,
            ).also { fragment ->
                fragment.cuts = stroke.cuts
                fragment.link = stroke.link
                fragment.group = stroke.group
                fragment.locked = stroke.locked
                fragment.sync = stroke.sync
            }
        }
    }

    private fun appendDistinct(run: MutableList<Sample>, sample: Sample) {
        val last = run.lastOrNull()
        if (last == null || hypot(last.x - sample.x, last.y - sample.y) > EPS) run += sample
    }

    private fun interpolate(a: Sample, b: Sample, t: Double): Sample = Sample(
        a.x + (b.x - a.x) * t,
        a.y + (b.y - a.y) * t,
        a.pressure + (b.pressure - a.pressure) * t,
        a.t + (b.t - a.t) * t,
    )

    private fun intersections(a: Sample, b: Sample, polygon: List<Pt>): List<Double> {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val values = mutableListOf(0.0, 1.0)
        for (i in polygon.indices) {
            val c = polygon[i]
            val d = polygon[(i + 1) % polygon.size]
            val ex = d.x - c.x
            val ey = d.y - c.y
            val denominator = dx * ey - dy * ex
            if (abs(denominator) < 1e-10) continue
            val qx = c.x - a.x
            val qy = c.y - a.y
            val t = (qx * ey - qy * ex) / denominator
            val u = (qx * dy - qy * dx) / denominator
            if (t in -EPS..(1.0 + EPS) && u in -EPS..(1.0 + EPS)) values += t.coerceIn(0.0, 1.0)
        }
        return values.sorted().fold(mutableListOf<Double>()) { out, t ->
            if (out.isEmpty() || abs(out.last() - t) > EPS) out += t
            out
        }
    }

    private const val EPS = 1e-6
}
