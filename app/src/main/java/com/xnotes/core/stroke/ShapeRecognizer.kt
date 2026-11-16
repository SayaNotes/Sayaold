package com.xnotes.core.stroke

import com.xnotes.core.geometry.Geometry
import com.xnotes.core.geometry.Pt
import com.xnotes.core.geometry.Rect
import com.xnotes.core.shapes.ShapeKind
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * A geometric shape inferred from a freehand stroke (the "hold to snap" gesture).
 * [start]/[end] are opposite corners of the bounding box (or the two endpoints for
 * [ShapeKind.LINE]); [vertices] carries the corner list (content px) for the
 * [ShapeKind.POLYGON] and [ShapeKind.POLYLINE] kinds and is null for the rest.
 */
data class RecognizedShape(
    val kind: ShapeKind,
    val start: Pt,
    val end: Pt,
    val vertices: List<Pt>? = null,
)

/**
 * Classifies a freehand stroke into a clean shape, or `null` when it is not a confident
 * match (the caller then leaves the stroke as ink).
 *
 * Pure and deterministic so it can be unit-tested on the plain JVM, like [StrokeEngine].
 * Works in page-local content px; every threshold is a fraction of the stroke's
 * bounding-box diagonal, so recognition is scale- (and zoom-) independent.
 *
 * Shapes recognized:
 *  - open straight stroke -> [ShapeKind.LINE]
 *  - open multi-segment zig-zag -> [ShapeKind.POLYLINE] (vertices preserved)
 *  - open smooth arc -> [ShapeKind.SPLINE] (fitted cubic sampled as a smooth editable spline)
 *  - closed round blob -> [ShapeKind.ELLIPSE] (snapped to a circle when nearly round)
 *  - closed n-gon with sharp corners -> [ShapeKind.RECTANGLE] when it is an upright box,
 *    else [ShapeKind.POLYGON] (three or more vertices preserved; sectors are handled separately)
 *
 * Corners drive the closed-shape decision: a smooth outline (no sharp turns) is the only
 * thing that becomes an ellipse, so a hexagon stays a polygon and a circle never does.
 */
object ShapeRecognizer {

    /** Fewer samples than this is a tap or tick, never a shape. */
    private const val MIN_POINTS = 8

    /** Bounding-box diagonal (content px) below which the stroke is too small to snap. */
    private const val MIN_DIAGONAL = 24.0

    /** |first-last| / diagonal at or under this counts the path as closed. */
    private const val CLOSED_GAP_FRAC = 0.22

    /** max perpendicular deviation / chord length at or under this is a straight line. */
    private const val LINE_DEV_FRAC = 0.08

    /** Points the path is resampled to before measuring roundness / corners. */
    private const val RESAMPLE_N = 64

    /** Denser resample used to retry corners hidden by the default wide window. */
    private const val FINE_RESAMPLE_N = 128
    private val FINE_CORNER_K = intArrayOf(5, 3, 2)
    private const val FINE_MAX_VERTS = 6

    /** RMS normalized ellipse residual at or under this is an ellipse/circle. */
    private const val ELLIPSE_RESIDUAL_FRAC = 0.11

    /** Turn (direction change) at a vertex at or above this counts as a corner. */
    private const val CORNER_ANGLE_DEG = 50.0

    private val CORNER_ANGLE_RAD = CORNER_ANGLE_DEG * PI / 180.0

    /** A candidate must also turn sharply over a tight window, separating close real vertices. */
    private const val SHARP_CORNER_DEG = 42.0

    private val SHARP_CORNER_RAD = SHARP_CORNER_DEG * PI / 180.0

    /** Shorter axis / longer axis at or above this snaps a recognized ellipse to a circle. */
    private const val CIRCLE_ASPECT_MIN = 0.80

    /** A 4-gon whose corners each sit within this·diagonal of a distinct bbox corner is an upright rectangle. */
    private const val RECT_CORNER_FRAC = 0.12

    /** Max edge bow / diagonal for a polygon/polyline edge to count as straight. */
    private const val EDGE_DEV_FRAC = 0.06

    /** More inferred corners than this means a noisy blob, not a drawn polygon. */
    private const val MAX_POLY_VERTS = 12

    /** One-cubic fit tolerance as a fraction of the stroke's diagonal. */
    private const val CURVE_FIT_ERROR_FRAC = 0.025
    private const val CURVE_FIT_MIN_ERROR = 1.5
    private const val CURVE_SAMPLES = 16

    /** Recognize from raw stroke samples (the page-local positions are what matter). */
    fun recognize(samples: List<Sample>): RecognizedShape? = recognizePoints(samples.map { it.pos })

    /**
     * Recognition mode for ordinary annotation: never turn a smooth freehand flourish or letter
     * into a spline. Only confident geometric shapes are committed automatically.
     */
    fun recognizeGeometric(samples: List<Sample>): RecognizedShape? =
        recognize(samples)?.takeUnless { it.kind == ShapeKind.SPLINE }

    /** Recognize from a bare list of page-local points; drives the unit tests directly. */
    fun recognizePoints(points: List<Pt>): RecognizedShape? {
        if (points.size < MIN_POINTS) return null
        val bbox = Rect.bounding(points)
        val diag = hypot(bbox.w, bbox.h)
        if (diag < MIN_DIAGONAL) return null

        val closed = points.first().distanceTo(points.last()) <= CLOSED_GAP_FRAC * diag
        return if (closed) recognizeClosed(points, bbox, diag) else recognizeOpen(points, diag)
    }

    // --- open paths: straight line or zig-zag polyline ---

    private fun recognizeOpen(points: List<Pt>, diag: Double): RecognizedShape? {
        val first = points.first()
        val last = points.last()
        // A stroke hugging its chord snaps to a straight line.
        val chord = first.distanceTo(last)
        if (chord > 1e-6) {
            val maxDev = points.maxOf { Geometry.distancePointToSegment(it, first, last) }
            if (maxDev / chord <= LINE_DEV_FRAC) return RecognizedShape(ShapeKind.LINE, first, last)
        }
        // Otherwise a multi-segment zig-zag with sharp corners and straight runs. Smooth open
        // paths are fitted as editable curves below rather than being discarded as plain ink.
        val path = resample(points, RESAMPLE_N)
        val peaks = cornerPeaks(path, wrap = false)
        if (peaks.isEmpty()) {
            // A smooth open path is a curve, not a failed polygon. Fit one cubic only when it
            // follows the original samples closely; complex/multi-inflection scribbles stay ink.
            val fitted = CubicFit.fitSampled(
                points,
                maxError = (diag * CURVE_FIT_ERROR_FRAC).coerceAtLeast(CURVE_FIT_MIN_ERROR),
                samples = CURVE_SAMPLES,
            )
            // A single cubic is ideal for a simple arc. For a smooth multi-inflection curve,
            // retain evenly spaced samples and let the editable Catmull-Rom spline trace them.
            val curvePoints = fitted ?: resample(points, CURVE_SAMPLES)
            if (curvePoints.size >= 3) {
                val box = Rect.bounding(curvePoints)
                return RecognizedShape(ShapeKind.SPLINE, box.topLeft, Pt(box.right, box.bottom), curvePoints)
            }
            return null
        }
        if (peaks.size > MAX_POLY_VERTS) return null
        val vertIdx = listOf(0) + peaks + listOf(path.size - 1)
        if (!edgesStraight(path, vertIdx, wrap = false, diag)) return null
        val verts = vertIdx.map { path[it] }
        val box = Rect.bounding(verts)
        return RecognizedShape(ShapeKind.POLYLINE, box.topLeft, Pt(box.right, box.bottom), verts)
    }

    // --- closed paths: polygon (incl. rectangle) or ellipse/circle ---

    private fun recognizeClosed(points: List<Pt>, bbox: Rect, diag: Double): RecognizedShape? {
        // Resample evenly around the loop (including the closing segment) so the corner/roundness
        // tests are insensitive to where the stroke started and to uneven sampling speed.
        val loop = resampleClosed(points, RESAMPLE_N)
        val topLeft = bbox.topLeft
        val bottomRight = Pt(bbox.right, bbox.bottom)

        // Sharp, straight-edged corners win: that is what tells a hexagon from a circle.
        val peaks = cornerPeaks(loop, wrap = true)
        // A sector has two straight radii and one circular arc: unlike a polygon, one of its
        // three boundary runs is curved. Keep the arc samples as an editable free polygon.
        if (peaks.size == 3) {
            recognizeSector(loop, peaks, bbox, diag)?.let { return it }
        }

        // A noisy hand-drawn triangle can produce corner peaks that are slightly displaced
        // from the true vertices. Fit a three-edge closed contour directly against the
        // resampled loop before allowing the generic polygon path to return extra corners.
        if (peaks.size in 3..6) {
            bestClosedTriangleVertices(loop, diag * EDGE_DEV_FRAC)?.let { vertices ->
                return RecognizedShape(ShapeKind.POLYGON, topLeft, bottomRight, vertices)
            }
        }

        if (peaks.size in 3..MAX_POLY_VERTS && edgesStraight(loop, peaks, wrap = true, diag)) {
            // The standard-resolution pass can detect extra jitter peaks on a real edge.
            // Simplify small candidate sets against the complete contour before returning;
            // allow three vertices so a noisy hand-drawn triangle is retained as a polygon.
            // Sector detection above takes precedence, so a circular sector is not mistaken
            // for a triangle.
            val rawVertices = peaks.map { loop[it] }
            val fittedVertices = if (peaks.size in 3..FINE_MAX_VERTS) {
                bestClosedPolygonVertices(loop, peaks, diag * EDGE_DEV_FRAC)
                    ?.takeIf { it.size < rawVertices.size }
            } else null
            val verts = fittedVertices ?: rawVertices
            return if (verts.size == 4 && isAxisAlignedRect(verts, bbox, diag)) {
                RecognizedShape(ShapeKind.RECTANGLE, topLeft, bottomRight)
            } else {
                RecognizedShape(ShapeKind.POLYGON, topLeft, bottomRight, verts)
            }
        }

        // A round outline still wins over a polygon retry.
        if (ellipseResidual(loop, bbox) <= ELLIPSE_RESIDUAL_FRAC) return ellipseOrCircle(bbox)

        // The default window can span a short edge and merge its two adjacent corners.
        // Retry on a denser loop with progressively tighter windows; cap this pass at six
        // vertices so a noisy outline cannot turn into a many-sided polygon.
        val fine = resampleClosed(points, FINE_RESAMPLE_N)
        for (window in FINE_CORNER_K) {
            val finePeaks = cornerPeaks(fine, wrap = true, window = window)
            if (finePeaks.size !in 3..FINE_MAX_VERTS) continue
            // Choose the fewest genuine corners whose connecting edges explain the complete
            // contour. This rejects noise peaks on a straight edge instead of trying to remove
            // them one at a time (which can preserve a chain of mutually noisy neighbours).
            val verts = bestClosedPolygonVertices(fine, finePeaks, diag * EDGE_DEV_FRAC) ?: continue
            return if (verts.size == 4 && isAxisAlignedRect(verts, bbox, diag)) {
                RecognizedShape(ShapeKind.RECTANGLE, topLeft, bottomRight)
            } else {
                RecognizedShape(ShapeKind.POLYGON, topLeft, bottomRight, verts)
            }
        }
        return null
    }

    /**
     * Recognize a hand-drawn circular sector without confusing an ordinary triangle for one.
     * The candidate must have exactly three corners, two straight radial sides meeting at one
     * corner, and a remaining boundary run whose samples stay at a nearly constant radius.
     */
    private fun recognizeSector(
        loop: List<Pt>,
        peaks: List<Int>,
        bbox: Rect,
        diag: Double,
    ): RecognizedShape? {
        val n = loop.size
        fun walk(from: Int, to: Int): List<Int> {
            val out = ArrayList<Int>()
            var at = from
            out.add(at)
            while (at != to && out.size <= n) {
                at = (at + 1) % n
                out.add(at)
            }
            return out
        }
        fun straight(indices: List<Int>): Boolean {
            if (indices.size < 2) return false
            val a = loop[indices.first()]
            val b = loop[indices.last()]
            if (a.distanceTo(b) < 1e-6) return false
            val tolerance = diag * 0.035
            return indices.drop(1).dropLast(1).all {
                Geometry.distancePointToSegment(loop[it], a, b) <= tolerance
            }
        }

        for (centerIndex in peaks) {
            val ends = peaks.filter { it != centerIndex }
            val route = walk(ends[0], ends[1])
            val arcIndices = if (centerIndex in route.drop(1).dropLast(1)) {
                walk(ends[1], ends[0])
            } else {
                route
            }
            if (arcIndices.size < 6 || centerIndex in arcIndices) continue
            val arcStart = arcIndices.first()
            val arcEnd = arcIndices.last()
            val firstRadius = walk(centerIndex, arcStart)
            val secondRadius = walk(arcEnd, centerIndex)
            if (!straight(firstRadius) || !straight(secondRadius)) continue

            val center = loop[centerIndex]
            val radii = arcIndices.map { loop[it].distanceTo(center) }
            val meanRadius = radii.average()
            if (meanRadius < diag * 0.15) continue
            val radialRms = kotlin.math.sqrt(radii.sumOf { (it - meanRadius) * (it - meanRadius) } / radii.size)
            if (radialRms / meanRadius > 0.10) continue

            var sweep = 0.0
            for (j in 1 until arcIndices.size) {
                val a = loop[arcIndices[j - 1]] - center
                val b = loop[arcIndices[j]] - center
                sweep += kotlin.math.abs(atan2(a.x * b.y - a.y * b.x, a.x * b.x + a.y * b.y))
            }
            if (sweep !in 0.25..5.8) continue

            val vertices = arcIndices.map { loop[it] } + center
            return RecognizedShape(ShapeKind.POLYGON, bbox.topLeft, Pt(bbox.right, bbox.bottom), vertices)
        }
        return null
    }

    /** Near-round ellipse -> a true circle (centred square box); a clear oval stays an ellipse. */
    private fun ellipseOrCircle(bbox: Rect): RecognizedShape {
        val longAxis = max(bbox.w, bbox.h)
        val shortAxis = min(bbox.w, bbox.h)
        val aspect = if (longAxis > 1e-9) shortAxis / longAxis else 1.0
        if (aspect < CIRCLE_ASPECT_MIN) {
            return RecognizedShape(ShapeKind.ELLIPSE, bbox.topLeft, Pt(bbox.right, bbox.bottom))
        }
        val r = (bbox.w + bbox.h) / 4.0
        val cx = bbox.centerX
        val cy = bbox.centerY
        return RecognizedShape(ShapeKind.ELLIPSE, Pt(cx - r, cy - r), Pt(cx + r, cy + r))
    }

    /**
     * Fallback for a three-corner stroke when local peak detection is noisy. Search ordered
     * triples on the small (64-point) resampled contour and accept only a non-degenerate triangle
     * whose three edges explain the entire loop within the normal polygon edge tolerance.
     * This is deliberately gated by the caller to strokes already showing 3–6 corner candidates.
     */
    private fun bestClosedTriangleVertices(path: List<Pt>, tolerance: Double): List<Pt>? {
        val n = path.size
        if (n < 12) return null
        var best: List<Pt>? = null
        var bestArea = 0.0
        for (a in 0 until n - 2) {
            for (b in a + 1 until n - 1) {
                for (c in b + 1 until n) {
                    val chosen = listOf(a, b, c)
                    if (!closedContourFits(path, chosen, tolerance)) continue
                    val p = path[a]
                    val q = path[b]
                    val r = path[c]
                    val area = kotlin.math.abs(
                        p.x * (q.y - r.y) + q.x * (r.y - p.y) + r.x * (p.y - q.y)
                    ) * 0.5
                    if (area > bestArea) {
                        bestArea = area
                        best = listOf(p, q, r)
                    }
                }
            }
        }
        val bounds = Rect.bounding(path)
        val minArea = hypot(bounds.w, bounds.h).let { it * it * 0.02 }
        return best?.takeIf { bestArea >= minArea }
    }

    /**
     * Finds the smallest subset of detected corner candidates whose closed edges stay close
     * to every point in the resampled contour. Enumerating the small candidate set (at most six)
     * avoids retaining chains of false peaks caused by hand jitter along one real straight edge.
     */
    private fun bestClosedPolygonVertices(
        path: List<Pt>,
        candidates: List<Int>,
        tolerance: Double,
    ): List<Pt>? {
        val maxCorners = min(FINE_MAX_VERTS, candidates.size)
        for (targetSize in 3..maxCorners) {
            val chosen = ArrayList<Int>(targetSize)
            var result: List<Int>? = null

            fun search(start: Int) {
                if (result != null) return
                if (chosen.size == targetSize) {
                    if (closedContourFits(path, chosen, tolerance)) result = chosen.toList()
                    return
                }
                val needed = targetSize - chosen.size
                for (i in start..(candidates.size - needed)) {
                    chosen.add(candidates[i])
                    search(i + 1)
                    chosen.removeAt(chosen.lastIndex)
                    if (result != null) return
                }
            }

            search(0)
            result?.let { indices -> return indices.map { path[it] } }
        }
        return null
    }

    /** Every contour sample must lie within [tolerance] of one of the proposed polygon edges. */
    private fun closedContourFits(path: List<Pt>, vertices: List<Int>, tolerance: Double): Boolean {
        val n = path.size
        for (edge in vertices.indices) {
            val from = vertices[edge]
            val to = vertices[(edge + 1) % vertices.size]
            val a = path[from]
            val b = path[to]
            var at = from
            while (at != to) {
                if (Geometry.distancePointToSegment(path[at], a, b) > tolerance) return false
                at = (at + 1) % n
            }
        }
        return true
    }

    /** True if the four [verts] each sit near a distinct corner of [bbox] (an upright rectangle). */
    private fun isAxisAlignedRect(verts: List<Pt>, bbox: Rect, diag: Double): Boolean {
        val corners = listOf(
            Pt(bbox.left, bbox.top), Pt(bbox.right, bbox.top),
            Pt(bbox.right, bbox.bottom), Pt(bbox.left, bbox.bottom),
        )
        val tol = RECT_CORNER_FRAC * diag
        val used = BooleanArray(corners.size)
        for (v in verts) {
            var best = -1
            var bestD = Double.MAX_VALUE
            for (c in corners.indices) {
                if (used[c]) continue
                val d = v.distanceTo(corners[c])
                if (d < bestD) {
                    bestD = d
                    best = c
                }
            }
            if (best < 0 || bestD > tol) return false
            used[best] = true
        }
        return true
    }

    /**
     * Indices of the corner peaks along [path]. The turn at each point is the angle between the
     * chord coming in and the chord going out (over a window so sampling noise doesn't fake
     * corners); a run of points clearing [CORNER_ANGLE_RAD] is one corner, reported at its
     * sharpest point. A closed loop ([wrap]) starts the scan at its straightest point so no corner
     * straddles the seam; an open path never treats its two ends as corners.
     */
    private fun cornerPeaks(path: List<Pt>, wrap: Boolean, window: Int = 0): List<Int> {
        val n = path.size
        if (n < 8) return emptyList()
        // Wide window detects overall direction change; tight window rejects the middle
        // of a short edge so two nearby vertices are not merged into one corner.
        val k = if (window > 0) window else (n / 12).coerceAtLeast(2)
        val turns = DoubleArray(n) { i ->
            if (!wrap && (i - k < 0 || i + k >= n)) {
                0.0
            } else {
                val prev = path[(i - k + n) % n]
                val cur = path[i]
                val next = path[(i + k) % n]
                angleBetween(cur - prev, next - cur)
            }
        }
        val sharp = BooleanArray(n) { i ->
            turns[i] >= CORNER_ANGLE_RAD && isSharpCorner(path, i, wrap)
        }
        val startAt = if (wrap) {
            var minIdx = 0
            for (i in 1 until n) if (turns[i] < turns[minIdx]) minIdx = i
            minIdx
        } else 0

        val peaks = ArrayList<Int>()
        var i = 0
        while (i < n) {
            val gi = (startAt + i) % n
            if (sharp[gi]) {
                var bestIdx = gi
                var bestTurn = turns[gi]
                i++
                while (i < n) {
                    val gj = (startAt + i) % n
                    if (!sharp[gj]) break
                    if (turns[gj] > bestTurn) {
                        bestTurn = turns[gj]
                        bestIdx = gj
                    }
                    i++
                }
                peaks.add(bestIdx)
            } else {
                i++
            }
        }
        peaks.sort()
        return peaks
    }

    /** Reject broad flowing bends: a real corner must also turn sharply over two samples. */
    private fun isSharpCorner(path: List<Pt>, i: Int, wrap: Boolean): Boolean {
        val n = path.size
        val tight = 2
        if (!wrap && (i - tight < 0 || i + tight >= n)) return true
        val prev = path[(i - tight + n) % n]
        val cur = path[i]
        val next = path[(i + tight) % n]
        return angleBetween(cur - prev, next - cur) >= SHARP_CORNER_RAD
    }

    /** True if every edge between consecutive vertices stays within [EDGE_DEV_FRAC]·diag of straight. */
    private fun edgesStraight(path: List<Pt>, vertIdx: List<Int>, wrap: Boolean, diag: Double): Boolean {
        val n = path.size
        val m = vertIdx.size
        if (m < 2) return false
        val tol = EDGE_DEV_FRAC * diag
        val edges = if (wrap) m else m - 1
        for (e in 0 until edges) {
            val i0 = vertIdx[e]
            val i1 = vertIdx[(e + 1) % m]
            val a = path[i0]
            val b = path[i1]
            var j = i0
            while (j != i1) {
                if (Geometry.distancePointToSegment(path[j], a, b) > tol) return false
                j = (j + 1) % n
                if (!wrap && j == 0) break // an open path never wraps past its end
            }
        }
        return true
    }

    /** RMS of `sqrt((x/rx)^2 + (y/ry)^2) - 1` about the bbox centre: 0 on a perfect inscribed ellipse. */
    private fun ellipseResidual(loop: List<Pt>, bbox: Rect): Double {
        val cx = bbox.center.x
        val cy = bbox.center.y
        val rx = (bbox.w / 2.0).coerceAtLeast(1e-6)
        val ry = (bbox.h / 2.0).coerceAtLeast(1e-6)
        var sumSq = 0.0
        for (p in loop) {
            val nx = (p.x - cx) / rx
            val ny = (p.y - cy) / ry
            val d = sqrt(nx * nx + ny * ny) - 1.0
            sumSq += d * d
        }
        return sqrt(sumSq / loop.size)
    }

    /** Angle in radians between two vectors; 0 when either is degenerate. */
    private fun angleBetween(u: Pt, v: Pt): Double {
        val lu = u.length()
        val lv = v.length()
        if (lu < 1e-9 || lv < 1e-9) return 0.0
        val cos = ((u.x * v.x + u.y * v.y) / (lu * lv)).coerceIn(-1.0, 1.0)
        return acos(cos)
    }

    /** Resample [points] to [n] points spaced evenly around the closed loop (last joins first). */
    private fun resampleClosed(points: List<Pt>, n: Int): List<Pt> =
        resample(points + points.first(), n + 1).let { if (it.size > n) it.subList(0, n) else it }

    /** Classic arc-length resampling to exactly [n] evenly-spaced points (spec-style). */
    private fun resample(points: List<Pt>, n: Int): List<Pt> {
        if (points.size <= 1 || n <= 1) return points
        val total = pathLength(points)
        if (total < 1e-9) return List(n) { points.first() }
        val step = total / (n - 1)
        val out = ArrayList<Pt>(n)
        out.add(points.first())
        var prev = points.first()
        var accum = 0.0
        var i = 1
        while (i < points.size && out.size < n) {
            val curr = points[i]
            val seg = prev.distanceTo(curr)
            if (seg < 1e-12) {
                i++
                continue
            }
            if (accum + seg >= step) {
                val t = (step - accum) / seg
                val np = Pt(prev.x + t * (curr.x - prev.x), prev.y + t * (curr.y - prev.y))
                out.add(np)
                prev = np
                accum = 0.0
            } else {
                accum += seg
                prev = curr
                i++
            }
        }
        while (out.size < n) out.add(points.last())
        return out
    }

    private fun pathLength(points: List<Pt>): Double {
        var len = 0.0
        for (i in 1 until points.size) len += points[i - 1].distanceTo(points[i])
        return len
    }
}
