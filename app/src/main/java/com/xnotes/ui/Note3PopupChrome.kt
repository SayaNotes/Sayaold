package com.xnotes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xnotes.core.model.Rgba
import com.xnotes.ui.icons.XnotesIcons
import com.xnotes.ui.theme.LocalPalette
import com.xnotes.ui.theme.composeColorScheme

/**
 * The Note3 popups use a bright white work surface and a charcoal title strip, independent
 * of the editor's appearance. Keep the app accent, but supply legible neutral chrome inside
 * the popup so OLED/dark themes cannot turn the reference panel dark or wash out its labels.
 */
@Composable
internal fun Note3PopupSurface(
    maxWidth: Dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val base = LocalPalette.current
    val note3Palette = remember(base) {
        base.copy(
            bg = Rgba(255, 255, 255),
            panel = Rgba(255, 255, 255),
            paper = Rgba(255, 255, 255),
            paperBorder = Rgba(205, 205, 205),
            border = Rgba(205, 205, 205),
            text = Rgba(32, 32, 32),
            textDim = Rgba(82, 82, 82),
            accent = Rgba(45, 98, 145),
            surface = Rgba(246, 246, 246),
            surfaceHi = Rgba(238, 238, 238),
            menuBg = Rgba(255, 255, 255),
            isDark = false,
            materialColors = base.materialColors.copy(
                primary = Rgba(45, 98, 145),
                onPrimary = Rgba(255, 255, 255),
                primaryContainer = Rgba(230, 240, 251),
                onPrimaryContainer = Rgba(31, 79, 131),
                onSurface = Rgba(32, 32, 32),
                onSurfaceVariant = Rgba(82, 82, 82),
                outline = Rgba(160, 160, 160),
                outlineVariant = Rgba(205, 205, 205),
            ),
        )
    }
    val shape = RoundedCornerShape(7.dp)
    CompositionLocalProvider(LocalPalette provides note3Palette) {
        MaterialTheme(colorScheme = note3Palette.composeColorScheme()) {
            androidx.compose.foundation.layout.Box(Modifier.padding(bottom = 8.dp)) {
                Column(
                    Modifier
                        .widthIn(max = maxWidth)
                        .fillMaxWidth()
                        .shadow(5.dp, shape)
                        .clip(shape)
                        .background(Color.White)
                        .border(1.dp, Color(0xFFC4C4C4), shape),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                    content = content,
                )
                // Small lower-left speech-bubble pointer from the original Note3 popup.
                Canvas(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 18.dp)
                        .size(width = 18.dp, height = 8.dp)
                        .offset(y = 7.dp),
                ) {
                    val pointer = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width, 0f)
                        lineTo(size.width * 0.30f, size.height)
                        close()
                    }
                    drawPath(pointer, Color.White)
                    drawPath(pointer, Color(0xFFC4C4C4), style = Stroke(width = 1.dp.toPx()))
                }
            }
        }
    }
}

/** Compact dark title strip, matching the original Note3 pen and shape tool windows. */
@Composable
internal fun Note3PopupHeader(title: String, onDismiss: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(24.dp)
            .background(Brush.verticalGradient(listOf(Color(0xFF454545), Color(0xFF171717))))
            .padding(start = 10.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        androidx.compose.foundation.layout.Box(
            Modifier.size(20.dp).clip(CircleShape).clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                XnotesIcons.close,
                contentDescription = "Close",
                tint = Color.White,
                modifier = Modifier.size(12.dp),
            )
        }
    }
}

/**
 * Compact metallic-track slider from the Note3 pen and shape panels. It edits the exact same
 * stored width values as Saya's existing slider; only the visible control is redrawn.
 */
@Composable
internal fun Note3ThicknessSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Slider(
        value = value,
        onValueChange = onValueChange,
        onValueChangeFinished = onValueChangeFinished,
        valueRange = valueRange,
        modifier = modifier.height(22.dp),
        colors = SliderDefaults.colors(
            thumbColor = Color(0xFFE4E4E4),
            activeTrackColor = Color(0xFF55585A),
            inactiveTrackColor = Color(0xFFB9BABC),
            activeTickColor = Color.Transparent,
            inactiveTickColor = Color.Transparent,
        ),
    )
}

/** The small circular live stroke sample shown beside Note3's thickness slider. */
@Composable
internal fun Note3StrokePreview(color: Color, width: Dp, modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Box(
        modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(Color(0xFFF5F5F5))
            .border(1.dp, Color(0xFFE0E0E0), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.layout.Box(
            Modifier
                .size(width.coerceIn(2.dp, 9.dp))
                .clip(CircleShape)
                .background(color),
        )
    }
}
