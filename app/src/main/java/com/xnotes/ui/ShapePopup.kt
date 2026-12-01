package com.xnotes.ui

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xnotes.R
import com.xnotes.core.model.Rgba
import com.xnotes.settings.SwatchRole
import com.xnotes.core.shapes.ConnectorPage
import com.xnotes.core.shapes.ConnectorPreset
import com.xnotes.core.shapes.ConnectorPresets
import com.xnotes.core.shapes.Head
import com.xnotes.core.shapes.ShapePage
import com.xnotes.core.shapes.ShapePreset
import com.xnotes.core.shapes.ShapePresets
import com.xnotes.core.tools.ShapeConfig
import com.xnotes.core.tools.ToolConversions
import com.xnotes.ui.icons.XnotesIcons
import com.xnotes.ui.theme.LocalPalette
import com.xnotes.ui.theme.toComposeColor
import kotlinx.coroutines.launch

/**
 * The shape tool's popup: its chips page by page, swiped sideways, the connectors below them the
 * same way, then the settings the chosen chip takes. A closed chip offers a fill with its own
 * colour, an open one or a connector a head at either end, and a star or polygon a minus/plus for
 * its count.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun ShapeConfigPopup(editor: ToolPopupHost, onDismiss: () -> Unit) {
    var config by remember { mutableStateOf(editor.hostShapeConfig) }
    var strokeWidthPreview by remember(config.preset) { mutableStateOf(config.strokeWidth.toFloat()) }
    var colorPickerOpen by remember { mutableStateOf(false) }
    var editingPaletteColor by remember { mutableStateOf<Int?>(null) }
    var advancedExpanded by remember { mutableStateOf(false) }

    fun emit(next: ShapeConfig, preview: Boolean = false) {
        config = next
        strokeWidthPreview = next.strokeWidth.toFloat()
        if (preview) editor.previewShapeConfig(next) else editor.updateShapeConfig(next)
    }

    // Cache the flattened preset list against the actual preference inputs. Building a fresh
    // list on every recomposition made remember(shapes) ineffective and needlessly rebuilt pages.
    val note3ShapeOrder = remember {
        listOf(
            "circle", "ellipse", "parallelogram", "right_triangle", "trapezoid",
            "triangle", "square", "rubber_band", "dotted_rubber_band", "dotted_line",
            "wave_line", "arrow", "line_segment",
        )
    }
    val shapes = remember(editor.hostHiddenShapes, editor.hostShapeOrder, note3ShapeOrder) {
        val available = ShapePresets.shown(editor.hostHiddenShapes, editor.hostShapeOrder).flatMap { it.presets }
        val byKey = available.associateBy { it.key }
        val reference = note3ShapeOrder.mapNotNull(byKey::get)
        reference + available.filterNot { it.key in note3ShapeOrder }
    }
    // One Note 3 page shows exactly fifteen tiles: recognizer plus fourteen shapes in 5 × 3.
    val shapePages = remember(shapes) { shapes.chunked(13) }
    val initialShapePage = config.shapePage.coerceIn(0, (shapePages.lastIndex).coerceAtLeast(0))
    var visibleShapePage by remember(shapes) { mutableStateOf(initialShapePage) }
    val page = visibleShapePage.coerceIn(0, (shapePages.lastIndex).coerceAtLeast(0))

    LaunchedEffect(config.shapePage, shapePages.size) {
        visibleShapePage = config.shapePage.coerceIn(0, (shapePages.lastIndex).coerceAtLeast(0))
    }

    fun changeShapePage(next: Int) {
        val safePage = next.coerceIn(0, (shapePages.lastIndex).coerceAtLeast(0))
        visibleShapePage = safePage
        if (config.shapePage != safePage) emit(config.copy(shapePage = safePage))
    }

    val paletteColors = editor.swatches(SwatchRole.SHAPE).take(14)
    val ink = editor.hostToolbarColors.getOrNull(editor.hostActiveColorIndex) ?: Rgba(0, 0, 0)
    val activeShapeColor = if (config.fill) config.fillColor ?: ink else ink
    val selected = ShapePresets.byKey(config.preset)
    val canFill = selected?.kind?.isClosed == true && config.connector == null

    DropdownMenu(
        expanded = true,
        onDismissRequest = onDismiss,
        modifier = Modifier.clip(RoundedCornerShape(26.dp)),
        frameless = true,
    ) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(80, easing = FastOutSlowInEasing)) +
                scaleIn(initialScale = 0.985f, animationSpec = tween(100, easing = FastOutSlowInEasing)) +
                slideInVertically(initialOffsetY = { it / 32 }, animationSpec = tween(95, easing = FastOutSlowInEasing)),
        ) {
        Column(
            Modifier.widthIn(max = 500.dp).fillMaxWidth()
                .shadow(14.dp, RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFFFAFAFA))
                .border(1.dp, Color(0xFFB8B8B8), RoundedCornerShape(18.dp)),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Row(
                Modifier.fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF3A3A3A), Color(0xFF050505))),
                        RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                    )
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        selected?.let { chipLabel(it) } ?: if (config.connector != null) "Connector" else "Choose a shape",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                    )
                    Text(
                        "Shape Recognizer",
                        color = Color(0xFFBDBDBD),
                        fontSize = 10.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                    )
                }
                Text(
                    "×",
                    color = Color.White,
                    fontSize = 22.sp,
                    modifier = Modifier.clip(CircleShape).clickable { onDismiss() }
                        .padding(horizontal = 5.dp),
                )
            }

            // Match the Note 3 panel proportions: the 5 × 3 shape grid is on the
            // left and the 3 × 5 colour rail is on the right.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Box(Modifier.weight(1f)) {
                            DesignedSizeSlider(
                                value = strokeWidthPreview,
                                valueRange = 1f..20f,
                                onValueChangeFinished = {
                                    emit(config.copy(strokeWidth = strokeWidthPreview.toDouble()))
                                },
                            ) {
                                strokeWidthPreview = it
                                emit(config.copy(strokeWidth = it.toDouble()), preview = true)
                            }
                        }
                        val widthFraction = ((strokeWidthPreview - 1f) / 19f).coerceIn(0f, 1f)
                        val previewDotSize = (4f + widthFraction * 26f).dp
                        Box(
                            Modifier.size(44.dp).clip(CircleShape)
                                .border(1.dp, Color(0xFFBFC3C7), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(Modifier.size(44.dp).clip(CircleShape)) {
                                val cell = size.width / 8f
                                for (y in 0 until 8) for (x in 0 until 8) {
                                    drawRect(
                                        color = if ((x + y) % 2 == 0) Color(0xFFFDFDFD) else Color(0xFFE2E3E4),
                                        topLeft = Offset(x * cell, y * cell),
                                        size = Size(cell, cell),
                                    )
                                }
                                drawCircle(Color.Black, radius = 4.dp.toPx())
                            }
                            Box(
                                Modifier.size(previewDotSize)
                                    .clip(CircleShape)
                                    .background(activeShapeColor.toComposeColor()),
                            )
                        }
                    }

                    Column(
                        Modifier.fillMaxWidth()
                            .shadow(5.dp, RoundedCornerShape(20.dp))
                            .clip(RoundedCornerShape(20.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFFE1E2E3), Color(0xFFFFFFFF))))
                            .border(1.dp, Color(0xFFB5B7B9), RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        if (shapePages.isNotEmpty()) {
                            // Compose one 5 × 3 grid at a time. Avoids nested pager measurement
                            // inside Material's dropdown popup, a known source of layout crashes.
                            // Horizontal swipes switch the lightweight page state.
                            var horizontalDrag by remember { mutableStateOf(0f) }
                            Box(
                                Modifier.fillMaxWidth().height(150.dp).pointerInput(page, shapePages.size) {
                                    detectHorizontalDragGestures(
                                        onDragEnd = {
                                            if (horizontalDrag < -48f) changeShapePage(page + 1)
                                            else if (horizontalDrag > 48f) changeShapePage(page - 1)
                                            horizontalDrag = 0f
                                        },
                                        onHorizontalDrag = { change, amount ->
                                            change.consume()
                                            horizontalDrag += amount
                                        },
                                    )
                                },
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(Modifier.weight(1f).height(46.dp), contentAlignment = Alignment.Center) {
                                            KindChip(
                                                XnotesIcons.shapeRecognize,
                                                "Recognize",
                                                selected = editor.hostShapeRecognitionEnabled,
                                                iconSize = 30.dp,
                                                note3Style = true,
                                                modifier = Modifier.fillMaxWidth().height(42.dp),
                                            ) {
                                                val enable = !editor.hostShapeRecognitionEnabled
                                                editor.setBucketFillArmed(false)
                                                editor.updateShapeRecognitionEnabled(enable)
                                                if (enable) editor.activatePenForShapeRecognition()
                                            }
                                        }
                                        shapePages[page].take(4).forEach { preset ->
                                            Box(Modifier.weight(1f).height(46.dp), contentAlignment = Alignment.Center) {
                                                KindChip(
                                                    ShapeIcons.of(preset),
                                                    chipLabel(preset),
                                                    selected = preset.key == config.preset,
                                                    latex = chipLatex(preset),
                                                    iconSize = 30.dp,
                                                    note3Style = true,
                                                    modifier = Modifier.fillMaxWidth().height(42.dp),
                                                ) {
                                                    editor.updateShapeRecognitionEnabled(false)
                                                    editor.setBucketFillArmed(false)
                                                    emit(config.choose(preset).copy(dashed = preset.key in setOf("dotted_rubber_band", "dotted_line")))
                                                }
                                            }
                                        }
                                        repeat((4 - shapePages[page].take(4).size).coerceAtLeast(0)) {
                                            Spacer(Modifier.weight(1f).height(46.dp))
                                        }
                                    }
                                    val remainingShapeTiles = shapePages[page].drop(4)
                                    for (rowIndex in 0..1) {
                                        val gridRow = remainingShapeTiles.drop(rowIndex * 5).take(5)
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterHorizontally),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            gridRow.forEach { preset ->
                                                Box(
                                                    modifier = Modifier.weight(1f).height(46.dp),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    KindChip(
                                                        ShapeIcons.of(preset),
                                                        chipLabel(preset),
                                                        selected = preset.key == config.preset,
                                                        latex = chipLatex(preset),
                                                        iconSize = 30.dp,
                                                        note3Style = true,
                                                        modifier = Modifier.fillMaxWidth().height(42.dp),
                                                    ) {
                                                        editor.updateShapeRecognitionEnabled(false)
                                                        editor.setBucketFillArmed(false)
                                                        emit(config.choose(preset).copy(dashed = preset.key in setOf("dotted_rubber_band", "dotted_line")))
                                                    }
                                                }
                                            }
                                            if (rowIndex == 1) {
                                                repeat((4 - gridRow.size).coerceAtLeast(0)) {
                                                    Spacer(Modifier.weight(1f).height(46.dp))
                                                }
                                                Box(Modifier.weight(1f).height(46.dp), contentAlignment = Alignment.Center) {
                                                    KindChip(
                                                        Icons.Default.FormatColorFill,
                                                        "Bucket fill",
                                                        selected = editor.hostBucketFillArmed,
                                                        iconSize = 30.dp,
                                                        note3Style = true,
                                                        modifier = Modifier.fillMaxWidth().height(42.dp),
                                                    ) { editor.setBucketFillArmed(!editor.hostBucketFillArmed) }
                                                }
                                            } else {
                                                repeat((5 - gridRow.size).coerceAtLeast(0)) {
                                                    Spacer(Modifier.weight(1f).height(46.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Text("No shapes available", color = LocalPalette.current.textDim.toComposeColor(), fontSize = 11.sp)
                        }
                    }
                }

                Column(
                    Modifier.width(140.dp).height(228.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF050505), Color(0xFF303030))))
                        .border(1.dp, Color(0xFF101010), RoundedCornerShape(17.dp))
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FlowRow(
                        maxItemsInEachRow = 3,
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        paletteColors.forEachIndexed { paletteIndex, color ->
                            val swatchColor = color.toComposeColor()
                            val isCurrent = color == activeShapeColor
                            Box(
                                Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
                                    .background(swatchColor)
                                    .then(
                                        if (isCurrent) Modifier
                                            .border(1.dp, Color.Black, RoundedCornerShape(6.dp))
                                            .border(2.5.dp, Color.White, RoundedCornerShape(6.dp))
                                        else Modifier.border(1.dp, Color(0xFF111111), RoundedCornerShape(6.dp)),
                                    )
                                    .combinedClickable(
                                        onClick = {
                                            editor.setSwatchColor(editor.hostActiveColorIndex, color)
                                            if (config.fill) emit(config.copy(fillColor = color))
                                        },
                                        onLongClick = { colorPickerOpen = false; editingPaletteColor = paletteIndex },
                                    ),
                            ) {}
                        }
                        // The final palette row leaves one spacer before the eyedropper;
                        // bucket fill lives on the recognizer tile, as in Note 3.
                        val remainder = paletteColors.size % 3
                        val spacerCells = (3 - remainder - 1).coerceAtLeast(0)
                        repeat(spacerCells) { Box(Modifier.size(40.dp)) }
                        Box(
                            Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF202124))
                                .border(1.dp, Color(0xFF080808), RoundedCornerShape(7.dp))
                                .clickable { editingPaletteColor = null; colorPickerOpen = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Default.Colorize,
                                contentDescription = "Choose custom colour",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    editingPaletteColor?.let { paletteIndex ->
                        val seed = paletteColors.getOrNull(paletteIndex)
                        if (seed != null) ColorPickerPopup(
                            initial = seed,
                            recents = editor.hostRecentColors,
                            onDismiss = { editingPaletteColor = null },
                            onPick = { picked ->
                                if (paletteIndex < paletteColors.size) editor.setSwatch(SwatchRole.SHAPE, paletteIndex, picked)
                                if (activeShapeColor == seed) {
                                    if (config.fill) emit(config.copy(fillColor = picked))
                                    else editor.setSwatchColor(editor.hostActiveColorIndex, picked)
                                }
                                editingPaletteColor = null
                            },
                        )
                    }

                    if (colorPickerOpen) {
                        ColorPickerPopup(
                            initial = activeShapeColor,
                            recents = editor.hostRecentColors,
                            onDismiss = { colorPickerOpen = false },
                            onPick = { picked ->
                                editor.setSwatchColor(editor.hostActiveColorIndex, picked)
                                if (config.fill) emit(config.copy(fillColor = picked))
                                colorPickerOpen = false
                            },
                        )
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 18.dp).clip(RoundedCornerShape(9.dp))
                    .clickable { advancedExpanded = !advancedExpanded }
                    .padding(horizontal = 2.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    "Advanced settings",
                    color = Color(0xFF303030),
                    fontSize = 12.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                )
                Text(
                    if (advancedExpanded) "⌃" else "⌄",
                    color = Color(0xFF55585B),
                    fontSize = 16.sp,
                )
            }

            if (advancedExpanded) {
                Box(Modifier.fillMaxWidth().height(1.dp).background(LocalPalette.current.border.toComposeColor()))
                ToggleRow("Dashed line", config.dashed, darkText = true) { emit(config.copy(dashed = it)) }
                ToggleRow("Snap to Align", config.snapToAlign, darkText = true) { emit(config.copy(snapToAlign = it)) }
                Text(
                    "Aligns edges, centres, matching dimensions and grid lines while drawing, moving or resizing shapes.",
                    color = Color(0xFF55585B),
                    fontSize = 10.sp,
                )
                if (canFill) {
                    ToggleRow("Fill shape", config.fill, darkText = true) { emit(config.copy(fill = it)) }
                    if (config.fill) {
                        SliderRow("Fill opacity", (config.fillAlpha * 100.0).toFloat(), 0f..100f, onChangeFinished = { emit(config) }, darkText = true) {
                            emit(config.copy(fillAlpha = (it / 100.0).coerceIn(0.0, 1.0)), preview = true)
                        }
                    }
                }
                ToggleRow("Bucket fill", editor.hostBucketFillArmed, darkText = true) { editor.setBucketFillArmed(it) }
                Text("Rotation snapping", color = Color(0xFF292929), fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(15, 45, 90).forEach { degrees ->
                        Text(
                            "$degrees°",
                            color = if (config.angleSnapDegrees == degrees) Color(0xFF168FE5) else Color(0xFF303030),
                            fontSize = 12.sp,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFE6E7E8))
                                .clickable { emit(config.copy(angleSnapDegrees = degrees)) }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }

        }
        }
    }
}

/**
 * The shape chips, [ShapePresets.COLUMNS] to a row, one family to a page, without the chips and
 * pages Preferences hides, in its order. The remembered page is an index into every page, hidden ones too.
 */
@Composable
private fun ShapePager(config: ShapeConfig, hidden: Set<String>, order: List<String>, columns: Int, onPage: (Int) -> Unit, onPick: (ShapePreset) -> Unit) {
    val pages = ShapePresets.shown(hidden, order)
    if (pages.isEmpty()) return
    val all = ShapePresets.pages.map { it.key }
    val initial = pages.indexOfFirst { it.key == all.getOrNull(config.shapePage) }.coerceAtLeast(0)
    val rows = pages.maxOf { (it.presets.size + columns - 1) / columns }
    ChipPager(pages.size, initial, { pageLabel(pages[it]) }, rows, { onPage(all.indexOf(pages[it].key)) }) { page ->
        for (row in pages[page].presets.chunked(columns)) {
            Row(horizontalArrangement = Arrangement.spacedBy(GAP.dp)) {
                for (p in row) KindChip(ShapeIcons.of(p), chipLabel(p), selected = p.key == config.preset, latex = chipLatex(p)) { onPick(p) }
            }
        }
    }
}

/** The connector chips, [ConnectorPresets.COLUMNS] to a row, two rows to a page, without those Preferences hides, in its order. */
@Composable
private fun ConnectorPager(config: ShapeConfig, hidden: Set<String>, order: List<String>, columns: Int, onPage: (Int) -> Unit, onPick: (ConnectorPreset) -> Unit) {
    val pages = ConnectorPresets.shown(hidden, order)
    if (pages.isEmpty()) return
    val all = ConnectorPresets.pages.map { it.key }
    val initial = pages.indexOfFirst { it.key == all.getOrNull(config.connectorPage) }.coerceAtLeast(0)
    ChipPager(pages.size, initial, { connectorPageLabel(pages[it]) }, ConnectorPresets.ROWS, { onPage(all.indexOf(pages[it].key)) }) { page ->
        for (row in pages[page].presets.chunked(columns)) {
            Row(horizontalArrangement = Arrangement.spacedBy(GAP.dp)) {
                for (p in row) KindChip(ShapeIcons.connector(p), stringResource(connectorLabel(p.key)), selected = p.key == config.preset) { onPick(p) }
            }
        }
    }
}

/**
 * Chips swiped sideways a page at a time: the page's caption above, the dots below, and every page
 * [rows] chips tall so a swipe never makes the popup jump. Remembers its page through [onPage].
 */
@Composable
private fun ChipPager(
    pageCount: Int,
    initialPage: Int,
    caption: (Int) -> Int,
    rows: Int,
    onPage: (Int) -> Unit,
    content: @Composable (Int) -> Unit,
) {
    val state = rememberPagerState(initialPage = initialPage.coerceIn(0, pageCount - 1)) { pageCount }
    LaunchedEffect(state.settledPage) { if (state.settledPage != initialPage) onPage(state.settledPage) }
    val palette = LocalPalette.current
    Text(
        stringResource(caption(state.currentPage)),
        color = palette.textDim.toComposeColor(),
        fontSize = 12.sp,
        modifier = Modifier.padding(bottom = 4.dp),
    )
    HorizontalPager(state = state, modifier = Modifier.fillMaxWidth().height((rows * CHIP + (rows - 1) * GAP).dp)) { page ->
        Column(verticalArrangement = Arrangement.spacedBy(GAP.dp)) { content(page) }
    }
    if (pageCount > 1) {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.Center) {
            for (i in 0 until pageCount) {
                val on = i == state.currentPage
                Box(
                    Modifier.padding(horizontal = 3.dp).size(6.dp).clip(CircleShape)
                        .background((if (on) palette.accent else palette.border).toComposeColor()),
                )
            }
        }
    }
}

/**
 * The fill's colour: the outline's own, or one of the toolbar's swatches, the same ones in the same
 * order. Tapping the chosen swatch again opens the picker on it, as the toolbar does, and the swatch
 * takes the new colour everywhere.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FillColourRow(chosen: Rgba?, ink: Rgba, host: SwatchHost, onPick: (Rgba?) -> Unit) {
    val palette = LocalPalette.current
    var editing by remember { mutableStateOf<Int?>(null) }
    Text(stringResource(R.string.caption_fill_colour), color = palette.text.toComposeColor(), fontSize = 12.sp)
    FlowRow(
        Modifier.padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Swatch(ink, selected = chosen == null, label = stringResource(R.string.fill_match_outline), mark = true) { onPick(null) }
        host.shownSwatches.forEachIndexed { i, c ->
            val colour = c.withAlpha(255)
            val on = chosen == colour
            Box {
                Swatch(colour, selected = on, label = null) { if (on) editing = i else onPick(colour) }
                if (editing == i) {
                    ColorPickerPopup(
                        initial = colour,
                        recents = host.hostRecentColors,
                        onDismiss = {
                            host.rememberSwatchColor(i)
                            editing = null
                        },
                        onPick = { picked ->
                            host.recolorSwatch(i, picked)
                            onPick(picked.withAlpha(255))
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun Swatch(color: Rgba, selected: Boolean, label: String?, mark: Boolean = false, onClick: () -> Unit) {
    val palette = LocalPalette.current
    val body = @Composable {
        Box(
            Modifier.size(26.dp).clip(CircleShape).background(color.toComposeColor())
                .then(
                    if (selected) Modifier
                        .border(1.dp, Color.Black, CircleShape)
                        .border(2.dp, Color.White, CircleShape)
                    else Modifier.border(1.dp, palette.border.toComposeColor(), CircleShape),
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (mark) {
                Icon(
                    XnotesIcons.link,
                    contentDescription = label,
                    tint = (if (color.luminance() > 0.55) Rgba(0, 0, 0) else Rgba(255, 255, 255)).toComposeColor(),
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
    if (label != null) Tooltip(label) { body() } else body()
}

/** One end's head: a chip for each, drawn on a short line. */
@Composable
private fun HeadRow(caption: String, chosen: Head, atStart: Boolean, onPick: (Head) -> Unit) {
    Text(caption, color = LocalPalette.current.text.toComposeColor(), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
    Row(Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(GAP.dp)) {
        for (h in Head.entries) KindChip(ShapeIcons.head(h, atStart), stringResource(headLabel(h)), selected = h == chosen) { onPick(h) }
    }
}

/** A star's points or a polygon's sides, a step at a time within what the kind can draw. */
@Composable
private fun CountRow(config: ShapeConfig, onChange: (Int) -> Unit) {
    val range = config.chip.kind.nRange ?: return
    val palette = LocalPalette.current
    val count = config.count.coerceIn(range.first, range.last)
    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(countLabel(config.chip.kind.countKind)),
            color = palette.text.toComposeColor(), fontSize = 12.sp, modifier = Modifier.width(120.dp),
        )
        StepButton("−", stringResource(R.string.count_fewer), enabled = count > range.first) { onChange(count - 1) }
        Text("$count", color = palette.text.toComposeColor(), fontSize = 14.sp, modifier = Modifier.width(36.dp).padding(horizontal = 8.dp))
        StepButton("+", stringResource(R.string.count_more), enabled = count < range.last) { onChange(count + 1) }
    }
}

@Composable
private fun StepButton(glyph: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    val palette = LocalPalette.current
    Tooltip(label) {
        Box(
            Modifier.size(30.dp).clip(CircleShape)
                .border(1.dp, palette.border.toComposeColor(), CircleShape)
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Text(glyph, color = (if (enabled) palette.text else palette.textDim).toComposeColor(), fontSize = 16.sp)
        }
    }
}

@StringRes
internal fun connectorPageLabel(page: ConnectorPage): Int =
    if (page.key == "uml") R.string.conn_page_uml else R.string.conn_page_connectors

@StringRes
internal fun connectorLabel(key: String): Int = when (key) {
    "conn_straight" -> R.string.conn_straight
    "conn_straight_arrow" -> R.string.conn_straight_arrow
    "conn_straight_both" -> R.string.conn_straight_both
    "conn_elbow" -> R.string.conn_elbow
    "conn_elbow_arrow" -> R.string.conn_elbow_arrow
    "conn_elbow_both" -> R.string.conn_elbow_both
    "conn_curved" -> R.string.conn_curved
    "conn_curved_arrow" -> R.string.conn_curved_arrow
    "conn_curved_both" -> R.string.conn_curved_both
    "conn_rounded" -> R.string.conn_rounded
    "conn_rounded_arrow" -> R.string.conn_rounded_arrow
    "conn_rounded_both" -> R.string.conn_rounded_both
    "uml_association" -> R.string.uml_association
    "uml_inheritance" -> R.string.uml_inheritance
    "uml_realization" -> R.string.uml_realization
    "uml_dependency" -> R.string.uml_dependency
    "uml_aggregation" -> R.string.uml_aggregation
    "uml_composition" -> R.string.uml_composition
    "uml_association_elbow" -> R.string.uml_association_elbow
    "uml_inheritance_elbow" -> R.string.uml_inheritance_elbow
    "uml_realization_elbow" -> R.string.uml_realization_elbow
    "uml_dependency_elbow" -> R.string.uml_dependency_elbow
    "uml_aggregation_elbow" -> R.string.uml_aggregation_elbow
    else -> R.string.uml_composition_elbow
}

@StringRes
internal fun pageLabel(page: ShapePage): Int = when (page.key) {
    "flowchart" -> R.string.shape_page_flowchart
    "arrows" -> R.string.shape_page_arrows
    "solids_math" -> R.string.shape_page_solids_math
    "functions" -> R.string.shape_page_functions
    else -> R.string.shape_page_basic
}

/** A chip's name: a function chip names what it plots, every other chip its kind. */
@Composable
internal fun chipLabel(p: ShapePreset): String =
    if (p.key.startsWith(ShapePresets.FUNCTION_PREFIX)) functionLabel(p.key.removePrefix(ShapePresets.FUNCTION_PREFIX))
    else stringResource(presetLabel(p.key))

@StringRes
internal fun presetLabel(key: String): Int = when (key) {
    "line" -> R.string.shape_line
    "line_segment" -> R.string.shape_line_segment
    "rubber_band" -> R.string.shape_rubber_band
    "dotted_rubber_band" -> R.string.shape_dotted_rubber_band
    "dotted_line" -> R.string.shape_dotted_line
    "wave_line" -> R.string.shape_wave_line
    "arrow" -> R.string.shape_arrow
    "spline" -> R.string.shape_spline
    "rectangle" -> R.string.shape_rectangle
    "rounded_rect" -> R.string.shape_rounded_rect
    "square" -> R.string.shape_square
    "capsule" -> R.string.shape_capsule
    "ellipse" -> R.string.shape_ellipse
    "circle" -> R.string.shape_circle
    "triangle" -> R.string.shape_triangle
    "right_triangle" -> R.string.shape_right_triangle
    "diamond" -> R.string.shape_diamond
    "parallelogram" -> R.string.shape_parallelogram
    "trapezoid" -> R.string.shape_trapezoid
    "pentagon" -> R.string.shape_pentagon
    "hexagon" -> R.string.shape_hexagon
    "octagon" -> R.string.shape_octagon
    "star" -> R.string.shape_star
    "cross" -> R.string.shape_cross
    "heart" -> R.string.shape_heart
    "cloud" -> R.string.shape_cloud
    "ring" -> R.string.shape_ring
    "pie" -> R.string.shape_pie
    "arc" -> R.string.shape_arc
    ShapePresets.FREE_POLYGON -> R.string.shape_free_polygon
    "flow_process" -> R.string.shape_flow_process
    "flow_alt_process" -> R.string.shape_flow_alt_process
    "flow_decision" -> R.string.shape_flow_decision
    "flow_data" -> R.string.shape_flow_data
    "flow_terminator" -> R.string.shape_flow_terminator
    "flow_preparation" -> R.string.shape_flow_preparation
    "flow_predefined" -> R.string.shape_flow_predefined
    "flow_internal_storage" -> R.string.shape_flow_internal_storage
    "flow_document" -> R.string.shape_flow_document
    "flow_multidocument" -> R.string.shape_flow_multidocument
    "flow_manual_input" -> R.string.shape_flow_manual_input
    "flow_manual_operation" -> R.string.shape_flow_manual_operation
    "flow_connector" -> R.string.shape_flow_connector
    "flow_off_page" -> R.string.shape_flow_off_page
    "flow_database" -> R.string.shape_flow_database
    "flow_direct_access" -> R.string.shape_flow_direct_access
    "flow_display" -> R.string.shape_flow_display
    "flow_delay" -> R.string.shape_flow_delay
    "flow_stored_data" -> R.string.shape_flow_stored_data
    "flow_sort" -> R.string.shape_flow_sort
    "flow_merge" -> R.string.shape_flow_merge
    "flow_extract" -> R.string.shape_flow_extract
    "flow_summing" -> R.string.shape_flow_summing
    "flow_or" -> R.string.shape_flow_or
    "arrow_right" -> R.string.shape_arrow_right
    "arrow_left" -> R.string.shape_arrow_left
    "arrow_up" -> R.string.shape_arrow_up
    "arrow_down" -> R.string.shape_arrow_down
    "arrow_left_right" -> R.string.shape_arrow_left_right
    "arrow_up_down" -> R.string.shape_arrow_up_down
    "arrow_quad" -> R.string.shape_arrow_quad
    "arrow_bent" -> R.string.shape_arrow_bent
    "arrow_u_turn" -> R.string.shape_arrow_u_turn
    "arrow_chevron" -> R.string.shape_arrow_chevron
    "arrow_pentagon" -> R.string.shape_arrow_pentagon
    "arrow_notched" -> R.string.shape_arrow_notched
    "arrow_curved_right" -> R.string.shape_arrow_curved_right
    "arrow_curved_left" -> R.string.shape_arrow_curved_left
    "arrow_circular" -> R.string.shape_arrow_circular
    "arrow_striped" -> R.string.shape_arrow_striped
    "arrow_bent_up" -> R.string.shape_arrow_bent_up
    "arrow_left_up" -> R.string.shape_arrow_left_up
    "callout_rect" -> R.string.shape_callout_rect
    "callout_round" -> R.string.shape_callout_round
    "callout_oval" -> R.string.shape_callout_oval
    "callout_thought" -> R.string.shape_callout_thought
    "callout_line" -> R.string.shape_callout_line
    "burst" -> R.string.shape_burst
    "solid_cube" -> R.string.shape_solid_cube
    "solid_cylinder" -> R.string.shape_solid_cylinder
    "solid_cone" -> R.string.shape_solid_cone
    "solid_sphere" -> R.string.shape_solid_sphere
    "solid_pyramid" -> R.string.shape_solid_pyramid
    "solid_tetrahedron" -> R.string.shape_solid_tetrahedron
    "solid_tri_prism" -> R.string.shape_solid_tri_prism
    "solid_hex_prism" -> R.string.shape_solid_hex_prism
    "solid_frustum" -> R.string.shape_solid_frustum
    "solid_hemisphere" -> R.string.shape_solid_hemisphere
    "math_axes_2d" -> R.string.shape_math_axes_2d
    "math_axes_3d" -> R.string.shape_math_axes_3d
    "math_number_line" -> R.string.shape_math_number_line
    "math_grid" -> R.string.shape_math_grid
    "math_angle" -> R.string.shape_math_angle
    "math_right_angle" -> R.string.shape_math_right_angle
    "math_curly_brace" -> R.string.shape_math_curly_brace
    "math_square_bracket" -> R.string.shape_math_square_bracket
    "math_round_bracket" -> R.string.shape_math_round_bracket
    else -> R.string.shape_polygon
}

@StringRes
internal fun countLabel(kind: com.xnotes.core.shapes.CountKind): Int = when (kind) {
    com.xnotes.core.shapes.CountKind.SIDES -> R.string.caption_sides
    com.xnotes.core.shapes.CountKind.POINTS -> R.string.caption_points
    com.xnotes.core.shapes.CountKind.TICKS -> R.string.caption_ticks
    com.xnotes.core.shapes.CountKind.CELLS -> R.string.caption_cells
}

@StringRes
private fun headLabel(head: Head): Int = when (head) {
    Head.NONE -> R.string.head_none
    Head.OPEN -> R.string.head_open
    Head.FILLED -> R.string.head_filled
    Head.HOLLOW_TRIANGLE -> R.string.head_hollow_triangle
    Head.FILLED_DIAMOND -> R.string.head_filled_diamond
    Head.HOLLOW_DIAMOND -> R.string.head_hollow_diamond
}

/** A chip is 38 dp across; six of them and their gaps fill the popup's 256 dp. */
private const val CHIP = 38
private const val GAP = 5
