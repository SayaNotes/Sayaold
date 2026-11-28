package com.xnotes.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.xnotes.core.tools.Tool

/**
 * Note3-reference pen illustrations redrawn as scalable vector artwork.
 *
 * The original guide shows dimensional pen bodies rather than flat app glyphs. These compact
 * shaded silhouettes reproduce that visual language while remaining crisp at tablet density.
 * Saya's Taper and Dashed extensions stay available alongside the Note3 core styles.
 */
@Composable
internal fun Note3PenArt(tool: Tool, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        when (tool) {
            Tool.PEN -> drawMarker()
            Tool.SPEED -> drawPaintbrush()
            Tool.TAPER -> drawTaper()
            Tool.HIGHLIGHTER -> drawHighlighter()
            Tool.CALLIGRAPHY -> drawCalligraphy()
            Tool.LASER -> drawLaser()
            Tool.STAMP -> drawStamp()
            else -> drawMarker()
        }
    }
}

private fun DrawScope.drawMarker() {
    val cx = size.width / 2f
    val bodyW = size.width * .43f
    val top = size.height * .29f
    val bottom = size.height * .96f
    drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0xFF08090A), Color(0xFF383B3D), Color(0xFF050606))),
        Offset(cx - bodyW / 2f, top),
        Size(bodyW, bottom - top),
        CornerRadius(bodyW * .18f),
    )
    val wood = Path().apply {
        moveTo(cx, size.height * .055f)
        lineTo(cx + bodyW * .47f, size.height * .30f)
        lineTo(cx - bodyW * .47f, size.height * .30f)
        close()
    }
    drawPath(wood, Brush.horizontalGradient(listOf(Color(0xFF9A6B2F), Color(0xFFE2B96D), Color(0xFF805321))))
    val lead = Path().apply {
        moveTo(cx, size.height * .055f)
        lineTo(cx + bodyW * .12f, size.height * .12f)
        lineTo(cx - bodyW * .12f, size.height * .12f)
        close()
    }
    drawPath(lead, Color(0xFF26211A))
    drawRect(Color(0xFF777A7B), Offset(cx - bodyW * .49f, top), Size(bodyW * .98f, size.height * .018f))
    drawRect(Color(0xFF55585A), Offset(cx - bodyW * .46f, bottom - size.height * .035f), Size(bodyW * .92f, size.height * .018f))
}

private fun DrawScope.drawPaintbrush() {
    val cx = size.width / 2f
    val handleW = size.width * .24f
    drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0xFF111315), Color(0xFF5B5F62), Color(0xFF090A0B))),
        Offset(cx - handleW / 2f, size.height * .30f),
        Size(handleW, size.height * .66f),
        CornerRadius(handleW * .24f),
    )
    val ferrule = Path().apply {
        moveTo(cx - handleW * .75f, size.height * .28f)
        lineTo(cx - handleW * .55f, size.height * .18f)
        lineTo(cx + handleW * .55f, size.height * .18f)
        lineTo(cx + handleW * .75f, size.height * .28f)
        close()
    }
    drawPath(ferrule, Brush.horizontalGradient(listOf(Color(0xFF777B7D), Color(0xFFE0E1E1), Color(0xFF6B6F71))))
    val bristles = Path().apply {
        moveTo(cx - handleW * .62f, size.height * .19f)
        lineTo(cx - handleW * .48f, size.height * .055f)
        quadraticTo(cx, size.height * .00f, cx + handleW * .48f, size.height * .055f)
        lineTo(cx + handleW * .62f, size.height * .19f)
        close()
    }
    drawPath(bristles, Brush.horizontalGradient(listOf(Color(0xFF684322), Color(0xFFD2A46C), Color(0xFF684322))))
    drawLine(
        Color(0xFF2B1D12),
        Offset(cx, size.height * .055f),
        Offset(cx, size.height * .18f),
        strokeWidth = size.width * .018f,
    )
}

private fun DrawScope.drawTaper() {
    val cx = size.width / 2f
    val w = size.width * .34f
    drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0xFF090A0B), Color(0xFF55585A), Color(0xFF090A0B))),
        Offset(cx - w / 2f, size.height * .28f),
        Size(w, size.height * .68f),
        CornerRadius(w * .14f),
    )
    val tip = Path().apply {
        moveTo(cx - w * .48f, size.height * .29f)
        lineTo(cx, size.height * .055f)
        lineTo(cx + w * .48f, size.height * .29f)
        close()
    }
    drawPath(tip, Brush.horizontalGradient(listOf(Color(0xFF9D733C), Color(0xFFE3BD7A), Color(0xFF8A602F))))
    drawRect(Color(0xFF777A7B), Offset(cx - w / 2f, size.height * .31f), Size(w, size.height * .025f))
}

private fun DrawScope.drawHighlighter() {
    val cx = size.width / 2f
    val w = size.width * .48f
    drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0xFF777B7D), Color(0xFFD6D8D9), Color(0xFF6A6E70))),
        Offset(cx - w / 2f, size.height * .22f),
        Size(w, size.height * .74f),
        CornerRadius(w * .12f),
    )
    val tip = Path().apply {
        moveTo(cx - w * .48f, size.height * .22f)
        lineTo(cx - w * .25f, size.height * .055f)
        lineTo(cx + w * .38f, size.height * .055f)
        lineTo(cx + w * .48f, size.height * .22f)
        close()
    }
    drawPath(tip, Brush.horizontalGradient(listOf(Color(0xFFBFC2C3), Color(0xFFF1F1F1), Color(0xFF8D9294))))
    drawRect(Color(0xFF55595B), Offset(cx - w / 2f, size.height * .28f), Size(w, size.height * .035f))
}

private fun DrawScope.drawCalligraphy() {
    val cx = size.width / 2f
    val w = size.width * .35f
    drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0xFF090A0B), Color(0xFF55585A), Color(0xFF090A0B))),
        Offset(cx - w / 2f, size.height * .34f),
        Size(w, size.height * .61f),
        CornerRadius(w * .14f),
    )
    val nib = Path().apply {
        moveTo(cx, size.height * .045f)
        lineTo(cx + w * .57f, size.height * .35f)
        lineTo(cx, size.height * .29f)
        lineTo(cx - w * .57f, size.height * .35f)
        close()
    }
    drawPath(nib, Brush.horizontalGradient(listOf(Color(0xFF34383A), Color(0xFFD0D1D1), Color(0xFF363A3C))))
    drawCircle(Color(0xFF202426), size.width * .035f, Offset(cx, size.height * .27f))
}

private fun DrawScope.drawLaser() {
    val cx = size.width / 2f
    val w = size.width * .25f
    drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0xFF050607), Color(0xFF65696B), Color(0xFF090A0B))),
        Offset(cx - w / 2f, size.height * .20f),
        Size(w, size.height * .76f),
        CornerRadius(w * .24f),
    )
    drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0xFF8B8F91), Color(0xFFE2E3E3), Color(0xFF777B7D))),
        Offset(cx - w * .68f, size.height * .18f),
        Size(w * 1.36f, size.height * .12f),
        CornerRadius(w * .12f),
    )
    drawCircle(Color(0xFFB33C35), size.width * .045f, Offset(cx, size.height * .12f))
}

private fun DrawScope.drawStamp() {
    val cx = size.width / 2f
    val w = size.width * .31f
    // Plain stamp head and stem: the selected glyph is rendered once on the barrel by the
    // selector/toolbar, so the artwork itself contains no decorative star or duplicate mark.
    drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0xFF777A7C), Color(0xFFE0E1E1), Color(0xFF65696B))),
        Offset(cx - w * .72f, size.height * .16f),
        Size(w * 1.44f, size.height * .20f),
        CornerRadius(w * .18f),
    )
    drawRoundRect(
        Brush.horizontalGradient(listOf(Color(0xFF08090A), Color(0xFF5B5E60), Color(0xFF08090A))),
        Offset(cx - w / 2f, size.height * .34f),
        Size(w, size.height * .62f),
        CornerRadius(w * .16f),
    )
    drawRect(Color(0xFFB9BCBE), Offset(cx - w * .50f, size.height * .38f), Size(w, size.height * .025f))
}
