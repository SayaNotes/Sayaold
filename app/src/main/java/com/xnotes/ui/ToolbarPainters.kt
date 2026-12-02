package com.xnotes.ui

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource

/**
 * Loads toolbar artwork through Compose's resource painter pipeline.
 *
 * Kept under the existing helper name so all toolbar and popup call sites share
 * the same resource-loading path. Compose handles both bitmap and vector drawables.
 * [preserveColor] remains part of the call contract for existing callers; artwork
 * is rendered in its original resource colors unless the caller applies a tint.
 */
@Composable
@Suppress("UNUSED_PARAMETER")
internal fun bitmapPainterResource(
    @DrawableRes resourceId: Int,
    preserveColor: Boolean = false,
): Painter = painterResource(id = resourceId)
