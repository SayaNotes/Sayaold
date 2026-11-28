package com.xnotes.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xnotes.core.model.Rgba
import com.xnotes.ui.theme.LocalPalette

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
    val shape = RoundedCornerShape(9.dp)
    CompositionLocalProvider(LocalPalette provides note3Palette) {
        Column(
            Modifier
                .widthIn(max = maxWidth)
                .fillMaxWidth()
                .shadow(10.dp, shape)
                .clip(shape)
                .background(Color.White)
                .border(1.dp, Color(0xFFBDBDBD), shape),
            verticalArrangement = Arrangement.spacedBy(0.dp),
            content = content,
        )
    }
}

/** Compact dark title strip, matching the original Note3 pen and shape tool windows. */
@Composable
internal fun Note3PopupHeader(title: String, onDismiss: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(30.dp)
            .background(Color(0xFF242424))
            .padding(start = 10.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        Text(
            "×",
            color = Color.White,
            fontSize = 20.sp,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onDismiss)
                .padding(horizontal = 3.dp),
        )
    }
}

/** The small circular live stroke sample shown beside Note3's thickness slider. */
@Composable
internal fun Note3StrokePreview(color: Color, width: Dp, modifier: Modifier = Modifier) {
    androidx.compose.foundation.layout.Box(
        modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(Color(0xFFF5F5F5))
            .border(1.dp, Color(0xFFE0E0E0), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.layout.Box(
            Modifier
                .fillMaxWidth(0.55f)
                .height(width.coerceIn(1.dp, 7.dp))
                .clip(RoundedCornerShape(50))
                .background(color),
        )
    }
}
