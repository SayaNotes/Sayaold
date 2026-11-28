package com.xnotes.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.unit.dp

/**
 * A compact, purpose-drawn icon family for Saya's Note3-style toolbar.
 *
 * These are original vector redraws of the reference tool concepts, not enlarged Material
 * glyphs: a slightly heavier charcoal outline, restrained blue details where useful, and
 * silhouettes that remain clear at the toolbar's real 20–22dp size.
 */
internal object Note3Glyphs {
    private val ink = Color(0xFF343638)
    private val blue = Color(0xFF4B86B8)

    private fun line(name: String, color: Color = ink, build: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).apply {
            addPath(
                pathData = PathBuilder().apply(build).nodes,
                stroke = SolidColor(color),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }.build()

    private fun fill(name: String, color: Color = ink, build: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            addPath(pathData = PathBuilder().apply(build).nodes, fill = SolidColor(color))
        }.build()

    val marker = line("note3-marker") {
        moveTo(8.0f, 3.0f); lineTo(16.0f, 3.0f); lineTo(16.0f, 17.0f)
        lineTo(12.0f, 22.0f); lineTo(8.0f, 17.0f); close()
        moveTo(8.0f, 7.0f); lineTo(16.0f, 7.0f)
    }

    val highlighter = line("note3-highlighter") {
        moveTo(5.0f, 15.0f); lineTo(14.0f, 4.0f); lineTo(20.0f, 10.0f); lineTo(11.0f, 19.0f); close()
        moveTo(5.0f, 15.0f); lineTo(3.0f, 21.0f); lineTo(9.0f, 19.0f)
        moveTo(14.0f, 4.0f); lineTo(17.0f, 2.0f); lineTo(22.0f, 7.0f); lineTo(20.0f, 10.0f)
    }

    val paintbrush = line("note3-paintbrush") {
        moveTo(5.0f, 19.0f); lineTo(14.0f, 10.0f)
        moveTo(4.0f, 20.0f); lineTo(8.0f, 19.0f); lineTo(5.0f, 16.0f); lineTo(4.0f, 20.0f)
        moveTo(12.0f, 12.0f); lineTo(16.0f, 8.0f)
        moveTo(14.0f, 10.0f); lineTo(18.0f, 6.0f)
        moveTo(16.0f, 8.0f); lineTo(20.0f, 4.0f)
        moveTo(16.0f, 8.0f); lineTo(18.0f, 10.0f)
        moveTo(18.0f, 6.0f); lineTo(20.0f, 8.0f)
    }

    val dashedPen = line("note3-dashed-pen") {
        moveTo(9.0f, 3.0f); lineTo(15.0f, 3.0f); lineTo(15.0f, 17.0f)
        lineTo(12.0f, 22.0f); lineTo(9.0f, 17.0f); close()
        moveTo(9.0f, 7.0f); lineTo(11.0f, 7.0f)
        moveTo(13.0f, 7.0f); lineTo(15.0f, 7.0f)
        moveTo(9.0f, 11.0f); lineTo(11.0f, 11.0f)
        moveTo(13.0f, 11.0f); lineTo(15.0f, 11.0f)
    }

    val calligraphy = line("note3-calligraphy") {
        moveTo(12.0f, 2.5f); lineTo(20.0f, 18.0f); lineTo(12.0f, 21.5f); lineTo(4.0f, 18.0f); close()
        moveTo(12.0f, 2.5f); lineTo(12.0f, 21.5f)
        moveTo(8.0f, 14.0f); lineTo(16.0f, 14.0f)
    }

    val laser = line("note3-laser") {
        moveTo(9.0f, 6.0f); lineTo(15.0f, 6.0f); lineTo(15.0f, 21.0f); lineTo(9.0f, 21.0f); close()
        moveTo(12.0f, 2.0f); lineTo(12.0f, 6.0f)
        moveTo(8.0f, 2.0f); lineTo(5.0f, 0.8f)
        moveTo(16.0f, 2.0f); lineTo(19.0f, 0.8f)
    }

    val stamp = line("note3-stamp") {
        moveTo(8.0f, 10.0f); lineTo(16.0f, 10.0f); lineTo(16.0f, 22.0f); lineTo(8.0f, 22.0f); close()
        moveTo(12.0f, 2.0f); lineTo(14.0f, 6.0f); lineTo(19.0f, 6.5f); lineTo(15.5f, 10.0f)
        lineTo(16.5f, 14.5f); lineTo(12.0f, 12.0f); lineTo(7.5f, 14.5f); lineTo(8.5f, 10.0f)
        lineTo(5.0f, 6.5f); lineTo(10.0f, 6.0f); close()
    }

    val stampPen = line("note3-stamp-pen") {
        moveTo(7.0f, 3.0f); lineTo(17.0f, 3.0f); lineTo(17.0f, 8.0f)
        lineTo(15.0f, 10.0f); lineTo(15.0f, 21.0f); lineTo(9.0f, 21.0f)
        lineTo(9.0f, 10.0f); lineTo(7.0f, 8.0f); close()
        moveTo(7.0f, 8.0f); lineTo(17.0f, 8.0f)
        moveTo(8.0f, 22.0f); lineTo(16.0f, 22.0f)
    }

    val select = fill("note3-select", ink) {
        moveTo(5.0f, 2.8f); lineTo(19.4f, 14.9f); lineTo(12.6f, 15.0f)
        lineTo(16.0f, 22.0f); lineTo(12.9f, 23.0f); lineTo(9.8f, 16.1f)
        lineTo(5.0f, 20.2f); close()
    }

    val lasso = line("note3-lasso") {
        moveTo(5.0f, 12.0f)
        curveTo(5.0f, 7.5f, 8.0f, 4.0f, 12.0f, 4.0f)
        curveTo(16.5f, 4.0f, 19.0f, 7.0f, 19.0f, 11.0f)
        curveTo(19.0f, 15.0f, 16.0f, 18.0f, 12.0f, 18.0f)
        curveTo(9.0f, 18.0f, 7.0f, 16.0f, 7.0f, 13.5f)
        moveTo(17.5f, 16.5f); lineTo(21.0f, 20.0f)
    }

    val eraser = line("note3-eraser") {
        moveTo(8.0f, 4.0f); lineTo(20.0f, 16.0f); lineTo(13.0f, 23.0f)
        lineTo(2.8f, 12.8f); lineTo(8.0f, 4.0f); close()
        moveTo(8.0f, 18.0f); lineTo(14.0f, 12.0f)
        moveTo(12.8f, 23.0f); lineTo(21.0f, 23.0f)
    }

    val shape = line("note3-shape", blue) {
        moveTo(3.5f, 17.5f); lineTo(3.5f, 6.5f); lineTo(14.5f, 6.5f); lineTo(14.5f, 17.5f); close()
        moveTo(14.5f, 17.5f); lineTo(19.0f, 5.0f); lineTo(22.0f, 18.5f); close()
    }

    val pan = ImageVector.Builder(
        name = "note3-roaming-hand",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f,
    ).apply {
        addPath(
            pathData = PathBuilder().apply {
                moveTo(8.0f, 21.0f)
                curveTo(6.8f, 20.2f, 6.1f, 18.5f, 5.6f, 17.0f)
                lineTo(3.8f, 13.4f)
                curveTo(3.1f, 12.0f, 3.8f, 10.8f, 5.0f, 10.5f)
                curveTo(6.0f, 10.2f, 6.7f, 10.9f, 7.2f, 12.0f)
                lineTo(8.5f, 14.0f)
                lineTo(8.5f, 5.5f)
                curveTo(8.5f, 4.0f, 9.4f, 3.0f, 10.6f, 3.0f)
                curveTo(11.8f, 3.0f, 12.6f, 4.0f, 12.6f, 5.5f)
                lineTo(12.6f, 12.0f)
                lineTo(13.2f, 4.8f)
                curveTo(13.3f, 3.5f, 14.2f, 2.7f, 15.3f, 2.8f)
                curveTo(16.5f, 2.9f, 17.1f, 3.8f, 17.0f, 5.1f)
                lineTo(16.5f, 12.0f)
                lineTo(17.7f, 7.7f)
                curveTo(18.1f, 6.5f, 19.1f, 6.0f, 20.1f, 6.4f)
                curveTo(21.2f, 6.8f, 21.6f, 7.8f, 21.2f, 9.1f)
                lineTo(19.4f, 17.2f)
                curveTo(18.9f, 20.0f, 16.7f, 22.0f, 13.8f, 22.0f)
                close()
            }.nodes,
            fill = SolidColor(Color(0xFFE8EEF3)),
            stroke = SolidColor(ink),
            strokeLineWidth = 1.7f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
        )
    }.build()

    val recognize = line("note3-recognize") {
        moveTo(5.0f, 19.0f); lineTo(14.5f, 4.0f); lineTo(18.0f, 6.0f); lineTo(8.5f, 21.0f); close()
        moveTo(13.0f, 7.0f); lineTo(16.5f, 9.0f)
        moveTo(15.0f, 17.0f); lineTo(21.0f, 17.0f)
        moveTo(16.0f, 20.0f); lineTo(21.0f, 20.0f)
    }

    val undo = line("note3-undo") {
        moveTo(8.0f, 7.0f); lineTo(3.5f, 11.0f); lineTo(8.0f, 15.0f)
        moveTo(4.0f, 11.0f); lineTo(13.0f, 11.0f)
        curveTo(17.0f, 11.0f, 20.0f, 13.0f, 20.0f, 17.0f)
    }

    val redo = line("note3-redo") {
        moveTo(16.0f, 7.0f); lineTo(20.5f, 11.0f); lineTo(16.0f, 15.0f)
        moveTo(20.0f, 11.0f); lineTo(11.0f, 11.0f)
        curveTo(7.0f, 11.0f, 4.0f, 13.0f, 4.0f, 17.0f)
    }

    val previous = line("note3-previous") {
        moveTo(15.5f, 5.0f); lineTo(8.5f, 12.0f); lineTo(15.5f, 19.0f)
    }

    val next = line("note3-next") {
        moveTo(8.5f, 5.0f); lineTo(15.5f, 12.0f); lineTo(8.5f, 19.0f)
    }

    val addPage = line("note3-add-page") {
        moveTo(5.0f, 3.0f); lineTo(15.0f, 3.0f); lineTo(19.0f, 7.0f); lineTo(19.0f, 21.0f); lineTo(5.0f, 21.0f); close()
        moveTo(15.0f, 3.5f); lineTo(15.0f, 7.5f); lineTo(19.0f, 7.5f)
        moveTo(12.0f, 11.0f); lineTo(12.0f, 18.0f)
        moveTo(8.5f, 14.5f); lineTo(15.5f, 14.5f)
    }

    val pages = line("note3-pages") {
        moveTo(6.0f, 3.0f); lineTo(17.0f, 3.0f); lineTo(20.0f, 6.0f); lineTo(20.0f, 20.0f); lineTo(6.0f, 20.0f); close()
        moveTo(17.0f, 3.5f); lineTo(17.0f, 6.5f); lineTo(20.0f, 6.5f)
        moveTo(3.0f, 6.0f); lineTo(3.0f, 22.0f); lineTo(17.0f, 22.0f)
        moveTo(9.0f, 10.0f); lineTo(17.0f, 10.0f)
        moveTo(9.0f, 13.0f); lineTo(17.0f, 13.0f)
    }

    val home = line("note3-home") {
        moveTo(3.0f, 11.0f); lineTo(12.0f, 3.5f); lineTo(21.0f, 11.0f)
        moveTo(5.5f, 10.0f); lineTo(5.5f, 20.5f); lineTo(18.5f, 20.5f); lineTo(18.5f, 10.0f)
        moveTo(9.5f, 20.5f); lineTo(9.5f, 14.0f); lineTo(14.5f, 14.0f); lineTo(14.5f, 20.5f)
    }

    val sidebar = line("note3-sidebar") {
        moveTo(3.0f, 4.0f); lineTo(21.0f, 4.0f); lineTo(21.0f, 20.0f); lineTo(3.0f, 20.0f); close()
        moveTo(9.0f, 4.0f); lineTo(9.0f, 20.0f)
        moveTo(12.0f, 8.0f); lineTo(18.0f, 8.0f)
        moveTo(12.0f, 12.0f); lineTo(18.0f, 12.0f)
        moveTo(12.0f, 16.0f); lineTo(16.0f, 16.0f)
    }
}
