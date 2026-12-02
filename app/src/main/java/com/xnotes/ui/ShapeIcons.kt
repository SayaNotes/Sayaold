package com.xnotes.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.unit.dp
import com.xnotes.core.geometry.Pt
import com.xnotes.core.geometry.Rect
import com.xnotes.core.infinite.MeshBuilder
import com.xnotes.core.model.ConnectorEnd
import com.xnotes.core.model.ConnectorItem
import com.xnotes.core.model.Rgba
import com.xnotes.core.model.ShapeItem
import com.xnotes.core.shapes.Axis
import com.xnotes.core.shapes.ConnectorPreset
import com.xnotes.core.shapes.Elbow
import com.xnotes.core.shapes.Head
import com.xnotes.core.shapes.PathRole
import com.xnotes.core.shapes.ShapeKind
import com.xnotes.core.shapes.ShapePath
import com.xnotes.core.shapes.ShapePreset
import com.xnotes.core.vector.PathFlattener
import com.xnotes.core.vector.VectorSeg

/**
 * Picker glyphs drawn from each kind's own geometry, so a chip always shows exactly what the kind
 * draws. They match the line-icon set: a 24 dp square, a 2 dp round stroke, no fill. The geometry
 * is built on a 48 unit grid so an arrowhead or a corner keeps its proportion at icon size.
 */
object ShapeIcons {

    private val cache = HashMap<String, ImageVector>()

    fun of(kind: ShapeKind, n: Int = kind.defaultN, adj: DoubleArray = kind.defaultAdj): ImageVector =
        cache.getOrPut("${kind.id}/$n/${adj.joinToString(",")}") { glyph(kind, n, adj, null) }

    /** A chip's glyph, a free kind's drawn from the outline the chip carries for it. */
    fun of(preset: ShapePreset): ImageVector = when (preset.key) {
        // The two Note 3 band tools are intentionally not geometric outlines: show their
        // actual connector/line behaviour so the otherwise-empty-looking tiles are recognisable.
        "rubber_band" -> cache.getOrPut("preset/rubber_band") { lineGlyph("rubber-band", dashed = false) }
        "dotted_rubber_band" -> cache.getOrPut("preset/dotted_rubber_band") { lineGlyph("dotted-rubber-band", dashed = true) }
        // Draw the straight dotted-line preset as separate diagonal dash segments. Its
        // generic LINE geometry otherwise makes the picker glyph look like a solid line.
        "dotted_line" -> cache.getOrPut("preset/dotted_line") { dottedLineGlyph() }
        else -> if (preset.iconPath == null) of(preset.kind, preset.n, preset.adj)
        else cache.getOrPut("preset/${preset.key}") { glyph(preset.kind, preset.n, preset.adj, preset.iconPath) }
    }

    /**
     * Compact toolbar glyph for the active shape. The toolbar mirrors the selected fill setting:
     * ordinary shapes remain hollow; only an explicitly filled shape is rendered solid.
     */
    fun toolbar(preset: ShapePreset, filled: Boolean): ImageVector =
        if (preset.key == "rubber_band" || preset.key == "dotted_rubber_band" || preset.key == "dotted_line") of(preset)
        else cache.getOrPut("toolbar/${preset.key}/$filled") {
            if (preset.iconPath == null) glyph(preset.kind, preset.n, preset.adj, null, filled)
            else glyph(preset.kind, preset.n, preset.adj, preset.iconPath, filled)
        }

    private fun dottedLineGlyph(): ImageVector {
        val path = PathBuilder().apply {
            moveTo(5f, 43f); lineTo(10f, 38f)
            moveTo(13f, 35f); lineTo(18f, 30f)
            moveTo(21f, 27f); lineTo(26f, 22f)
            moveTo(29f, 19f); lineTo(34f, 14f)
            moveTo(37f, 11f); lineTo(43f, 5f)
        }.nodes
        return ImageVector.Builder(
            name = "dotted-line",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = GRID,
            viewportHeight = GRID,
        ).addPath(
            pathData = path,
            stroke = SolidColor(Color(0xFF151515)),
            strokeLineWidth = 5.2f,
            strokeLineCap = StrokeCap.Butt,
            strokeLineJoin = StrokeJoin.Miter,
        ).build()
    }

    private fun lineGlyph(name: String, dashed: Boolean): ImageVector {
        val path = PathBuilder().apply {
            if (dashed) {
                // Dashes follow the same three-point zig-zag as the solid rubber band.
                moveTo(5f, 38f); lineTo(8f, 31f)
                moveTo(10f, 26f); lineTo(13f, 19f)
                moveTo(15f, 14f); lineTo(17f, 9f)
                moveTo(17f, 9f); lineTo(20f, 16f)
                moveTo(22f, 21f); lineTo(25f, 28f)
                moveTo(27f, 33f); lineTo(30f, 38f)
                moveTo(30f, 38f); lineTo(33f, 31f)
                moveTo(35f, 26f); lineTo(38f, 19f)
                moveTo(40f, 14f); lineTo(43f, 9f)
            } else {
                moveTo(5f, 38f)
                lineTo(17f, 9f)
                lineTo(30f, 38f)
                lineTo(43f, 9f)
            }
        }.nodes
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = GRID,
            viewportHeight = GRID,
        ).addPath(
            // A dark outer contour with a slim blue inner stroke gives these line-only
            // tools the same layered Note 3 treatment as the filled geometry chips.
            pathData = path,
            stroke = SolidColor(Color(0xFF151515)),
            strokeLineWidth = (STROKE.toFloat() + 1.8f),
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ).addPath(
            pathData = path,
            stroke = SolidColor(Color(0xFF151515)),
            strokeLineWidth = 2.2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        ).build()
    }

    private fun glyph(kind: ShapeKind, n: Int, adj: DoubleArray, path: List<com.xnotes.core.vector.VectorContour>?, filled: Boolean = true): ImageVector {
        val box = boxFor(kind)
        val start = if (kind.isEndpointShape) Pt(box.left, box.bottom) else box.topLeft
        val end = if (kind.isEndpointShape) Pt(box.right, box.top) else Pt(box.right, box.bottom)
        return build("shape-${kind.id}", ShapeItem(kind, start, end, Rgba(255, 255, 255), STROKE, path = path, adj = adj.copyOf(), n = n), filled)
    }

    /** A head picker's glyph: a short line ending in [head], at its left end for a start picker. */
    fun head(head: Head, atStart: Boolean): ImageVector =
        cache.getOrPut("head/${head.id}/$atStart") {
            val line = ShapeItem(
                ShapeKind.LINE, Pt(8.0, 24.0), Pt(40.0, 24.0), Rgba(255, 255, 255), STROKE,
                headStart = if (atStart) head else Head.NONE, headEnd = if (atStart) Head.NONE else head,
            )
            build("head-${head.id}", line)
        }

    /** A connector chip's glyph: its routing from the bottom left to the top right, heads and dashes drawn. */
    fun connector(preset: ConnectorPreset): ImageVector =
        cache.getOrPut("connector/${preset.key}") {
            val c = ConnectorItem(
                preset.routing, ConnectorEnd(Pt(8.0, 38.0)), ConnectorEnd(Pt(40.0, 10.0)), Rgba(255, 255, 255), STROKE,
                preset.headStart, preset.headEnd,
            )
            if (preset.routing.orthogonal) c.elbow = Elbow(Axis.H, doubleArrayOf(24.0))
            val paths = c.paths().map { p ->
                if (preset.dashed != true || p.role != PathRole.STROKE_ONLY) return@map p
                // An icon has no dash effect, so the dashes are cut out of the line itself.
                val runs = p.contours.flatMap { MeshBuilder.dashRuns(PathFlattener.flatten(it, 0.25), ICON_DASH, ICON_GAP, it.closed) }
                ShapePath(runs.filter { it.size >= 2 }.map { ShapePath.lines(it, closed = false) }, p.role)
            }
            build("connector-${preset.key}", paths)
        }

    private fun build(name: String, item: ShapeItem, filled: Boolean = true): ImageVector = build(name, item.paths(), filled)

    private fun build(name: String, paths: List<ShapePath>, filled: Boolean = true): ImageVector {
        val builder = ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = GRID,
            viewportHeight = GRID,
        )
        // Note 3's geometric tiles use a pale-blue interior with a dark outline.
        // Paint fills first so the original geometry remains crisp above them.
        val fillPaths = if (filled) paths.filter { it.role.fills && it.role != PathRole.HEAD_FILLED } else emptyList()
        if (fillPaths.isNotEmpty()) {
            // Monochrome blue water-glass body: depth comes from layered blue tones,
            // never white or another colour. The translucent inner edge gives a wet-glass sheen.
            builder.addPath(pathData = nodes(fillPaths), fill = SolidColor(Color(0xFF8EC9F5)))
            builder.addPath(
                pathData = nodes(fillPaths),
                stroke = SolidColor(Color(0xFFD9F0FF)),
                strokeLineWidth = 1.35f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
        builder.addPath(
            pathData = nodes(paths.filter { it.role.strokes }),
            stroke = SolidColor(Color(0xFF151515)),
            strokeLineWidth = STROKE.toFloat(),
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
        // Filled arrowheads keep their solid outline colour, not the shape's blue fill.
        val solid = paths.filter { it.role == PathRole.HEAD_FILLED }
        if (solid.isNotEmpty()) builder.addPath(pathData = nodes(solid), fill = SolidColor(Color(0xFF8EC9F5)))
        return builder.build()
    }

    private fun nodes(paths: List<ShapePath>) = PathBuilder().apply {
        for (path in paths) {
            for (c in path.contours) {
                moveTo(c.start.x.toFloat(), c.start.y.toFloat())
                for (s in c.segments) when (s) {
                    is VectorSeg.Line -> lineTo(s.end.x.toFloat(), s.end.y.toFloat())
                    is VectorSeg.Cubic -> curveTo(
                        s.c1.x.toFloat(), s.c1.y.toFloat(), s.c2.x.toFloat(), s.c2.y.toFloat(),
                        s.end.x.toFloat(), s.end.y.toFloat(),
                    )
                }
                if (c.closed) close()
            }
        }
    }.nodes

    /** Where a kind sits on the grid: centred, as big as its aspect allows inside 38 by 34. */
    private fun boxFor(kind: ShapeKind): Rect {
        if (kind.isEndpointShape) return Rect(10.0, 10.0, 28.0, 28.0)
        val aspect = kind.iconAspect.coerceIn(0.3, 3.0)
        val h = minOf(MAX_W / aspect, MAX_H)
        val w = h * aspect
        return Rect((GRID - w) / 2.0, (GRID - h) / 2.0, w, h)
    }

    private const val GRID = 48f
    private const val STROKE = 4.0
    private const val ICON_DASH = 7.0
    private const val ICON_GAP = 5.0
    private const val MAX_W = 38.0
    private const val MAX_H = 34.0
}
