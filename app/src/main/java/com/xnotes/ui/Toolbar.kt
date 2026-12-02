package com.xnotes.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatColorFill
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xnotes.R
import com.xnotes.settings.ToolbarPosition
import com.xnotes.core.model.Rgba
import com.xnotes.core.tools.Tool
import com.xnotes.core.tools.ToolbarItem
import com.xnotes.platform.ImageDecoder
import com.xnotes.ui.icons.XnotesIcons
import com.xnotes.ui.theme.LocalPalette
import com.xnotes.ui.theme.toComposeColor
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun Toolbar(
    editor: Editor,
    onToggleFullscreen: () -> Unit,
    onOpenBackstage: () -> Unit,
    onInsertImage: () -> Unit,
    onAddStickers: () -> Unit,
    onClosePane: (() -> Unit)? = null,
    onImportTemplate: () -> Unit = {},
    onInsertAudio: () -> Unit = {},
    onRecordAudio: () -> Unit = {},
    onTakePhoto: () -> Unit = {},
    onImagePage: () -> Unit = {},
) {
    PreloadSizeControlArtwork()
    // Resolve resource vectors once, then retain the lookup table across toolbar recompositions.
    val penIcon = ImageVector.vectorResource(R.drawable.ic_stroke_regular)
    val dashedIcon = ImageVector.vectorResource(R.drawable.ic_stroke_dashed)
    val calligraphyIcon = ImageVector.vectorResource(R.drawable.ic_stroke_calligraphy)
    val speedIcon = ImageVector.vectorResource(R.drawable.ic_stroke_speed)
    val taperIcon = ImageVector.vectorResource(R.drawable.ic_stroke_taper)
    val laserIcon = ImageVector.vectorResource(R.drawable.ic_laser_pen)
    val stampIcon = ImageVector.vectorResource(R.drawable.ic_stamp_pen)
    val highlighterIcon = ImageVector.vectorResource(R.drawable.ic_stroke_highlighter)
    val toolIcons: Map<Tool, ImageVector> = remember(
        penIcon, dashedIcon, calligraphyIcon, speedIcon, taperIcon, laserIcon, stampIcon, highlighterIcon,
    ) {
        mapOf(
            Tool.PEN to penIcon,
            Tool.DASHED to dashedIcon,
            Tool.CALLIGRAPHY to calligraphyIcon,
            Tool.SPEED to speedIcon,
            Tool.TAPER to taperIcon,
            Tool.LASER to laserIcon,
            Tool.STAMP to stampIcon,
            Tool.HIGHLIGHTER to highlighterIcon,
            Tool.ERASER to XnotesIcons.eraser,
            Tool.PAN to XnotesIcons.pan,
            Tool.SELECT to XnotesIcons.select,
            // The rectangular cursor and freehand lasso use their own distinct reference glyphs.
            Tool.LASSO to XnotesIcons.lasso,
            Tool.SCREENSHOT to XnotesIcons.scissors,
            Tool.SHAPE to XnotesIcons.shape,
            Tool.TEXT to XnotesIcons.text,
            Tool.TEXT_BOX to XnotesIcons.textBox,
            Tool.TABLE to XnotesIcons.table,
            Tool.MARKUP to XnotesIcons.markup,
            Tool.TAPE to XnotesIcons.tape,
            Tool.INSERT_SPACE to XnotesIcons.insertSpace,
        )
    }
    var configForTool by remember { mutableStateOf<Tool?>(null) }
    var switcherIndex by remember { mutableStateOf<Int?>(null) }
    var renaming by remember { mutableStateOf(false) }
    @Composable
    fun Item(item: ToolbarItem) = ToolbarItemView(
        editor = editor,
        item = item,
        toolIcons = toolIcons,
        configForTool = configForTool,
        setConfigForTool = { configForTool = it },
        switcherIndex = switcherIndex,
        setSwitcherIndex = { switcherIndex = it },
        onRename = { renaming = true },
        onOpenBackstage = onOpenBackstage,
        onInsertImage = onInsertImage,
        onTakePhoto = onTakePhoto,
        onImagePage = onImagePage,
        onAddStickers = onAddStickers,
        onToggleFullscreen = onToggleFullscreen,
        onImportTemplate = onImportTemplate,
        onInsertAudio = onInsertAudio,
        onRecordAudio = onRecordAudio,
    )
    if (editor.readerMode) {
        // Reader mode mirrors the annotating toolbar's bare icon treatment. Only Home and
        // Page Overview remain at the left; Reader (return to annotation) sits immediately
        // to the left of page navigation at the right.
        ToolbarFrame(
            armed = null,
            trailing = onClosePane?.let { { ClosePaneButton(it) } },
            separateSections = true,
        ) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Item(ToolbarItem.HOME)
                    Item(ToolbarItem.SIDEBAR)
                }
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ToolbarIcon(Icons.Outlined.AutoStories, stringResource(R.string.reader_exit)) { editor.exitReader() }
                    Item(ToolbarItem.PAGE_NAV)
                }
            }
        }
    } else {
        // Keep the three independent islands anchored to the screen edges. Track the two
        // writing gaps in the coordinate space of ToolbarFrame's own touch surface.
        val sections = editor.toolbarLayout.visibleSections
        val gapBounds = remember(sections.size) { mutableMapOf<Int, android.graphics.RectF>() }
        val gapCoordinates = remember(sections.size) { mutableMapOf<Int, LayoutCoordinates>() }
        val toolbarCoordinates = remember { arrayOfNulls<LayoutCoordinates>(1) }
        val gapForwarding = remember(editor) { booleanArrayOf(false) }
        val attachedToBottom = LocalToolbarLook.current.position == ToolbarPosition.BOTTOM
        val navigationInset = with(LocalDensity.current) {
            WindowInsets.navigationBars.getBottom(this).toDp()
        }
        val onStylusEvent: (android.view.MotionEvent) -> Boolean = { event ->
            if (event.actionMasked == android.view.MotionEvent.ACTION_DOWN) {
                val stylus = event.getToolType(event.actionIndex) in setOf(
                    android.view.MotionEvent.TOOL_TYPE_STYLUS,
                    android.view.MotionEvent.TOOL_TYPE_ERASER,
                )
                gapForwarding[0] = stylus && gapBounds.values.any { bounds ->
                    event.x >= bounds.left && event.x < bounds.right &&
                        event.y >= bounds.top && event.y < bounds.bottom
                }
            }
            val forward = gapForwarding[0]
            if (forward) {
                val target = editor.view
                val location = IntArray(2)
                target.getLocationOnScreen(location)
                val forwarded = android.view.MotionEvent.obtain(event)
                forwarded.offsetLocation(
                    event.rawX - event.x - location[0],
                    event.rawY - event.y - location[1],
                )
                try {
                    target.dispatchTouchEvent(forwarded)
                } finally {
                    forwarded.recycle()
                }
                if (event.actionMasked == android.view.MotionEvent.ACTION_UP ||
                    event.actionMasked == android.view.MotionEvent.ACTION_CANCEL
                ) {
                    gapForwarding[0] = false
                }
            }
            forward
        }
        ToolbarFrame(
            armed = if (editor.tool == Tool.SELECT || editor.tool == Tool.LASSO) Tool.LASSO else editor.tool,
            trailing = onClosePane?.let { { ClosePaneButton(it) } },
            separateSections = true,
            onStylusEvent = onStylusEvent,
            modifier = if (attachedToBottom && navigationInset > 0.dp) Modifier.offset(y = -navigationInset) else Modifier,
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coordinates ->
                        toolbarCoordinates[0] = coordinates.parentLayoutCoordinates ?: coordinates
                        gapCoordinates.forEach { (index, gap) ->
                            updateCanvasGapBounds(index, gap, toolbarCoordinates[0], gapBounds)
                        }
                    },
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.Bottom,
            ) {
                sections.forEachIndexed { index, section ->
                    if (index > 0) {
                        CanvasStylusGap(
                            index = index,
                            gapBounds = gapBounds,
                            gapCoordinates = gapCoordinates,
                            toolbarCoordinates = toolbarCoordinates,
                            modifier = Modifier.weight(1f).height(LocalBar.current.thickness),
                        )
                    }
                    ToolbarSectionSurface(
                        edgeSection = index == 0 || index == sections.lastIndex,
                        compact = true,
                    ) {
                        section.visibleEntries.forEach { entry ->
                            if (entry.item == ToolbarItem.PAGE_NAV) {
                                ToolbarIcon(XnotesIcons.plus, stringResource(R.string.add_page), image = bitmapPainterResource(R.drawable.toolbar_add_page, preserveColor = true)) { editor.addPage() }
                            }
                            if (index == sections.lastIndex) {
                                Row { Item(entry.item) }
                            } else Item(entry.item)
                        }
                    }
                }
            }
        }
    }

    if (renaming) {
        val renameFailed = stringResource(R.string.err_rename_note)
        RenameDialog(
            initial = editor.title,
            onConfirm = { name ->
                renaming = false
                if (!editor.renameCurrentDocument(name)) editor.message = renameFailed
            },
            onDismiss = { renaming = false },
        )
    }
}

/**
 * Measures one transparent toolbar gap. The actual stylus listener lives on ToolbarFrame so it
 * receives the event before the toolbar glide handler; this spacer only reports its hit bounds.
 * Finger input is deliberately left untouched.
 */
@Composable
private fun CanvasStylusGap(
    index: Int,
    gapBounds: MutableMap<Int, android.graphics.RectF>,
    gapCoordinates: MutableMap<Int, LayoutCoordinates>,
    toolbarCoordinates: Array<LayoutCoordinates?>,
    modifier: Modifier = Modifier,
) {
    Spacer(
        modifier.onGloballyPositioned { coordinates ->
            gapCoordinates[index] = coordinates
            updateCanvasGapBounds(index, coordinates, toolbarCoordinates[0], gapBounds)
        },
    )
}

private fun updateCanvasGapBounds(
    index: Int,
    coordinates: LayoutCoordinates,
    parent: LayoutCoordinates?,
    gapBounds: MutableMap<Int, android.graphics.RectF>,
) {
    val parentCoordinates = parent ?: return
    val topLeft = parentCoordinates.localPositionOf(coordinates, Offset.Zero)
    val bounds = gapBounds.getOrPut(index) { android.graphics.RectF() }
    bounds.set(
        topLeft.x,
        topLeft.y,
        topLeft.x + coordinates.size.width,
        topLeft.y + coordinates.size.height,
    )
}

/**
 * One of the three independent Note 3-style toolbar islands. The artwork stays on the
 * controls themselves; this is only the softly raised, warm-white tray behind each group.
 */
@Composable
private fun ToolbarSectionSurface(
    edgeSection: Boolean,
    compact: Boolean = false,
    content: @Composable () -> Unit,
) {
    val bar = LocalBar.current
    val attachedToBottom = LocalToolbarLook.current.position == ToolbarPosition.BOTTOM
    // The lower edge is square and flush with the display edge; only the upper corners
    // remain rounded. At the top edge the treatment is mirrored.
    val island = if (attachedToBottom) {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
    } else {
        RoundedCornerShape(topStart = 0.dp, topEnd = 0.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
    }
    // Slightly enlarge every key in the three islands so it uses the tray's
    // height more completely, while retaining a small, even porcelain margin.
    val islandBar = bar.copy(button = bar.button + 4.dp, icon = bar.icon * 1.08f)
    CompositionLocalProvider(LocalBar provides islandBar, LocalToolbarIslands provides true) {
        Row(
            Modifier
                .height(bar.thickness)
                .shadow(5.dp, island, clip = false)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            androidx.compose.ui.graphics.Color.White.copy(alpha = 0.98f),
                            androidx.compose.ui.graphics.Color(0xFFF0F0F0).copy(alpha = 0.97f),
                        ),
                    ),
                    island,
                )
                .border(
                    1.dp,
                    androidx.compose.ui.graphics.Color.White.copy(alpha = 0.92f),
                    island,
                )
                .padding(horizontal = 3.dp),
            // Keep all keys seated on the bottom baseline; none float above the tray.
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            content()
        }
    }
}

/** Renders one toolbar item by id, reusing the same controls/popups the bar has always used. */
@Composable
private fun ToolbarItemView(
    editor: Editor,
    item: ToolbarItem,
    toolIcons: Map<Tool, ImageVector>,
    configForTool: Tool?,
    setConfigForTool: (Tool?) -> Unit,
    switcherIndex: Int?,
    setSwitcherIndex: (Int?) -> Unit,
    onRename: () -> Unit,
    onOpenBackstage: () -> Unit,
    onInsertImage: () -> Unit,
    onTakePhoto: () -> Unit,
    onImagePage: () -> Unit,
    onAddStickers: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onImportTemplate: () -> Unit,
    onInsertAudio: () -> Unit,
    onRecordAudio: () -> Unit,
) {
    when (item) {
        // Canvas-only items; a stored paged layout can never hold one, so nothing is drawn.
        ToolbarItem.WAYPOINTS, ToolbarItem.MINIMAP -> Unit

        ToolbarItem.HOME -> ToolbarIcon(
            XnotesIcons.home,
            stringResource(R.string.toolbar_home),
            image = bitmapPainterResource(R.drawable.toolbar_home, preserveColor = true),
        ) { onOpenBackstage() }
        // A name has no room down a side rail.
        ToolbarItem.TITLE -> if (!LocalBar.current.vertical) Tooltip(stringResource(R.string.rename_note)) {
            Label(
                if (editor.state.document.displayName == null && editor.state.document.path == null) stringResource(R.string.untitled) else editor.title,
                modifier = Modifier
                    .widthIn(max = 160.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .clickable { onRename() },
            )
        }
        ToolbarItem.READER ->
            ToolbarIcon(Icons.Outlined.AutoStories, stringResource(R.string.tool_reader)) { editor.enterReader() }
        ToolbarItem.SIDEBAR ->
            Box {
                val sidebarActive = editor.sidebarVisible && editor.sidePanelTab == SidePanelTab.PAGES && !editor.sidebarOnRight
                val sidebarLift by animateFloatAsState(
                    if (sidebarActive) 1f else 0f,
                    tween(190),
                    label = "sidebarPageCounterLift",
                )
                ToolbarIcon(
                    XnotesIcons.thumbnails,
                    stringResource(R.string.side_panel),
                    active = sidebarActive,
                    shortcut = Keys.SIDEBAR,
                    image = bitmapPainterResource(R.drawable.toolbar_sidebar, preserveColor = true),
                ) {
                    if (sidebarActive) {
                        editor.sidebarVisible = false
                    } else {
                        editor.sidebarOnRight = false
                        editor.sidePanelTab = SidePanelTab.PAGES
                        editor.sidebarVisible = true
                    }
                }
                // The page counter is a separate overlay, so mirror the button's selected
                // lift/scale; otherwise the thumbnail artwork rises while its number appears
                // to slide down relative to the icon when the sidebar opens.
                Text(
                    (editor.pageIndex + 1).toString(),
                    color = androidx.compose.ui.graphics.Color(0xFF202020),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Center).graphicsLayer {
                        val selectedScale = 1f + 0.055f * sidebarLift
                        scaleX = selectedScale
                        scaleY = selectedScale
                        translationY = -10.dp.toPx() * sidebarLift
                    },
                )
            }

        ToolbarItem.PEN, ToolbarItem.DASHED, ToolbarItem.CALLIGRAPHY, ToolbarItem.SPEED,
        ToolbarItem.TAPER, ToolbarItem.LASER, ToolbarItem.STAMP, ToolbarItem.HIGHLIGHTER, ToolbarItem.ERASER, ToolbarItem.PAN,
        ToolbarItem.SELECT, ToolbarItem.LASSO, ToolbarItem.SCREENSHOT, ToolbarItem.SHAPE,
        ToolbarItem.TEXT, ToolbarItem.TEXT_BOX, ToolbarItem.TABLE, ToolbarItem.TAPE, ToolbarItem.INSERT_SPACE -> {
            val tool = Tool.fromId(item.id)
            if (tool != null) ToolButton(editor, tool, toolIcons[tool], toolIcons, configForTool, setConfigForTool)
        }

        // Marks a PDF's text, so a note without a PDF has no use for it.
        ToolbarItem.MARKUP ->
            if (editor.hasPdf) ToolButton(editor, Tool.MARKUP, toolIcons[Tool.MARKUP], toolIcons, configForTool, setConfigForTool)

        ToolbarItem.WAND ->
            ToolbarIcon(XnotesIcons.magicWand, stringResource(R.string.tool_wand), active = editor.wandEnabled) { editor.toggleWand() }
        ToolbarItem.RULER ->
            ToolbarIcon(XnotesIcons.ruler, stringResource(R.string.tool_ruler), active = editor.rulerVisible) { editor.toggleRuler() }

        ToolbarItem.IMAGE -> NoteInsertMenu(editor, onInsertImage, onTakePhoto, onImagePage, onAddStickers, onInsertAudio, onRecordAudio)

        ToolbarItem.HANDWRITING_TEXT ->
            ToolbarIcon(
                XnotesIcons.penToText,
                "Handwriting to text",
                active = editor.liveHandwritingToTextEnabled,
                image = bitmapPainterResource(R.drawable.toolbar_handwriting_to_text, preserveColor = true),
            ) { editor.toggleLiveHandwritingToText() }

        ToolbarItem.UNDO -> ToolbarIcon(XnotesIcons.undo, stringResource(R.string.undo), enabled = editor.canUndo, shortcut = Keys.UNDO, image = bitmapPainterResource(R.drawable.toolbar_undo, preserveColor = true)) { editor.undo() }
        ToolbarItem.REDO -> ToolbarIcon(XnotesIcons.redo, stringResource(R.string.redo), enabled = editor.canRedo, shortcut = Keys.REDO, image = bitmapPainterResource(R.drawable.toolbar_redo, preserveColor = true)) { editor.redo() }

        ToolbarItem.PAGE_NAV -> {
            ToolbarIcon(
                XnotesIcons.prev,
                stringResource(R.string.previous_page),
                shortcut = Keys.PREV_PAGE,
                image = bitmapPainterResource(R.drawable.toolbar_previous_page, preserveColor = true),
            ) { editor.prevPage() }
            Box {
                val rightSidebarActive = editor.sidebarVisible &&
                    editor.sidePanelTab == SidePanelTab.PAGES && editor.sidebarOnRight
                val rightSidebarLift by animateFloatAsState(
                    if (rightSidebarActive) 1f else 0f,
                    tween(190),
                    label = "rightSidebarPageCounterLift",
                )
                ToolbarIcon(
                    XnotesIcons.thumbnails,
                    stringResource(R.string.side_panel),
                    active = rightSidebarActive,
                    image = bitmapPainterResource(R.drawable.toolbar_sidebar, preserveColor = true),
                ) {
                    val rightPagesOpen = editor.sidebarVisible &&
                        editor.sidePanelTab == SidePanelTab.PAGES && editor.sidebarOnRight
                    if (rightPagesOpen) {
                        editor.sidebarVisible = false
                    } else {
                        editor.sidebarOnRight = true
                        editor.sidePanelTab = SidePanelTab.PAGES
                        editor.sidebarVisible = true
                    }
                }
                Text(
                    (editor.pageIndex + 1).toString(),
                    color = androidx.compose.ui.graphics.Color(0xFF202020),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Center).graphicsLayer {
                        val selectedScale = 1f + 0.055f * rightSidebarLift
                        scaleX = selectedScale
                        scaleY = selectedScale
                        translationY = -10.dp.toPx() * rightSidebarLift
                    },
                )
            }
            ToolbarIcon(XnotesIcons.next, stringResource(R.string.next_page), shortcut = Keys.NEXT_PAGE, image = bitmapPainterResource(R.drawable.toolbar_next_page, preserveColor = true)) { editor.nextPage() }
        }
        ToolbarItem.SEARCH -> {
            val open = editor.sidebarVisible && editor.sidePanelTab == SidePanelTab.SEARCH
            ToolbarIcon(XnotesIcons.search, stringResource(R.string.search), active = open) {
                if (open) editor.sidebarVisible = false else editor.openSearch()
            }
        }
        ToolbarItem.STYLES -> StylesButton(editor, onImportTemplate)
        ToolbarItem.MARGINS -> MarginsButton(editor)
        ToolbarItem.VIEW -> ViewButton(editor)

        ToolbarItem.ZOOM -> {
            ToolbarIcon(XnotesIcons.zoomOut, stringResource(R.string.zoom_out), enabled = !editor.zoomLocked, shortcut = Keys.ZOOM_OUT) { editor.zoomOut() }
            var zoomMenuOpen by remember { mutableStateOf(false) }
            Box {
                Tooltip(stringResource(R.string.title_zoom)) {
                    Label(
                        "${editor.zoomPercent}%",
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.extraSmall)
                            .clickable { zoomMenuOpen = true },
                    )
                }
                if (zoomMenuOpen) ZoomMenuPopup(editor) { zoomMenuOpen = false }
            }
            ToolbarIcon(XnotesIcons.zoomIn, stringResource(R.string.zoom_in), enabled = !editor.zoomLocked, shortcut = Keys.ZOOM_IN) { editor.zoomIn() }
        }
        ToolbarItem.FIT -> FitMenu(editor)
        ToolbarItem.ZOOM_LOCK -> ToolbarIcon(
            if (editor.zoomLocked) XnotesIcons.lock else XnotesIcons.unlock,
            stringResource(if (editor.zoomLocked) R.string.unlock_zoom else R.string.lock_zoom),
            active = editor.zoomLocked,
        ) { editor.toggleZoomLock() }

        ToolbarItem.FULLSCREEN -> ToolbarIcon(XnotesIcons.fullscreen, stringResource(R.string.toolbar_fullscreen), shortcut = Keys.FULLSCREEN) { onToggleFullscreen() }

        ToolbarItem.COLORS -> editor.toolbarColors.take(editor.toolbarColorCount).forEachIndexed { i, color ->
            Box {
                Swatch(
                    color = color.toComposeColor(),
                    active = i == editor.activeColorIndex,
                    drag = editor,
                    ink = color,
                    onClick = { if (i == editor.activeColorIndex) setSwitcherIndex(i) else editor.pickColor(i) },
                )
                if (switcherIndex == i) ColorSwitcherPopup(editor, i) { setSwitcherIndex(null) }
            }
        }
    }
}

/** A stroke/edit tool button: arms the tool, and re-clicking an armed config tool opens its popup. */
@Composable
private fun ToolButton(
    editor: Editor,
    tool: Tool,
    icon: ImageVector?,
    toolIcons: Map<Tool, ImageVector>,
    configForTool: Tool?,
    setConfigForTool: (Tool?) -> Unit,
) {
    // Resolve the selected pen style before choosing either its bitmap artwork or its
    // vector fallback. Both representations must track the same active pen.
    val penFamilySlot = tool.isPenPanelStyle
    val penFamilyActive = penFamilySlot && editor.tool.isPenPanelStyle
    val displayTool = if (penFamilySlot) {
        editor.tool.takeIf { it.isPenPanelStyle }
            ?: editor.lastPenTool.takeIf { it.isPenPanelStyle }
            ?: tool
    } else tool
    val displayIcon = when {
        tool == Tool.SHAPE -> when {
            editor.hostBucketFillArmed -> Icons.Default.FormatColorFill
            editor.hostShapeRecognitionEnabled -> XnotesIcons.shapeRecognize
            editor.hostShapeConfig.connector != null -> ShapeIcons.connector(editor.hostShapeConfig.connector!!)
            else -> ShapeIcons.toolbar(editor.hostShapeConfig.chip, editor.hostShapeConfig.fill)
        }
        penFamilySlot -> toolIcons[displayTool] ?: icon
        else -> icon
    }
    // Toolbar glyphs share the same black ink as the supplied Note 3 artwork.
    if (displayIcon == null) return
    if (tool == Tool.LASSO) {
        val selectionActive = editor.tool == Tool.SELECT || editor.tool == Tool.LASSO
        Box {
            ToolbarIcon(
                icon = displayIcon,
                contentDescription = stringResource(R.string.tool_lasso),
                image = bitmapPainterResource(R.drawable.toolbar_lasso, preserveColor = true),
                active = selectionActive,
                iconTint = androidx.compose.ui.graphics.Color(0xFF252525),
                glideKey = Tool.LASSO,
                hint = stringResource(R.string.hint_lasso_tap_hold),
                shortcut = PAGED_TOOL_KEYS[Tool.LASSO],
                onLongClick = {
                    editor.selectTool(Tool.LASSO)
                    setConfigForTool(null)
                },
            ) {
                if (editor.tool == Tool.SELECT || editor.tool == Tool.LASSO) {
                    setConfigForTool(editor.tool)
                } else {
                    editor.selectTool(editor.lastLassoTool)
                    setConfigForTool(null)
                }
            }
            if (configForTool == Tool.SELECT || configForTool == Tool.LASSO) {
                SelectConfigPopup(
                    editor,
                    configForTool ?: Tool.SELECT,
                    onSelectTool = { next -> editor.selectTool(next); setConfigForTool(null) },
                ) { setConfigForTool(null) }
            }
        }
        return
    }
    // The selected style remains active in the shared pen family, even if the toolbar
    // contains only one of its pen slots.
    val popupTool = displayTool
    val selectionModeActive = tool == Tool.SELECT && editor.tool == Tool.LASSO
    val armed = penFamilyActive || editor.tool == tool || selectionModeActive
    val configurable = tool.isStroke || tool == Tool.SHAPE || tool == Tool.ERASER || tool == Tool.SELECT || tool == Tool.LASSO || tool == Tool.TEXT || tool == Tool.TABLE || tool == Tool.MARKUP || tool == Tool.TAPE
    // Use the compact Note 3 toolbar artwork for each selected pen style. The larger
    // selector illustrations remain exclusively inside the Pen Panel.
    // Use the dedicated Note 3 nib silhouettes in the toolbar. These are separate
    // from the full-size selector artwork and can be ink-tinted without recolouring
    // the pen barrel or losing the individual nib designs.
    val ballpointToolbarNib = ImageVector.vectorResource(R.drawable.ic_toolbar_ballpoint_up)
    val calligraphyToolbarNib = ImageVector.vectorResource(R.drawable.ic_toolbar_calligraphy_up)
    val taperToolbarNib = ImageVector.vectorResource(R.drawable.ic_toolbar_taper_up)
    val highlighterToolbarNib = ImageVector.vectorResource(R.drawable.ic_toolbar_highlighter_up)
    val speedToolbarNib = ImageVector.vectorResource(R.drawable.ic_toolbar_speed_nib)
    val customToolbarArtwork = when (displayTool) {
        Tool.PEN -> R.drawable.toolbar_marker_pen
        Tool.CALLIGRAPHY -> R.drawable.toolbar_calligraphy_pen
        Tool.SPEED -> R.drawable.speed_pen_toolbar_icon
        Tool.TAPER -> R.drawable.toolbar_taper_pen
        Tool.LASER -> R.drawable.toolbar_laser
        Tool.STAMP -> 0
        Tool.HIGHLIGHTER -> R.drawable.toolbar_highlighter
        Tool.ERASER -> R.drawable.toolbar_eraser
        Tool.PAN -> R.drawable.toolbar_pan
        else -> 0
    }
    val toolbarNib: ImageVector? = if (customToolbarArtwork != 0) null else when (displayTool) {
        // The reference shows the complete graphite-and-wood pencil, not a detached nib.
        Tool.PEN -> null
        Tool.DASHED -> ballpointToolbarNib
        Tool.CALLIGRAPHY -> calligraphyToolbarNib
        Tool.TAPER -> taperToolbarNib
        Tool.SPEED -> speedToolbarNib
        Tool.HIGHLIGHTER -> highlighterToolbarNib
        else -> null
    }
    // Use the exact pencil silhouette for the main Pen key. Other pen families keep
    // their own dedicated nib/artwork. Laser and Stamp are never ink-tinted.
    val toolbarPenArtwork = if (customToolbarArtwork == 0 && penFamilySlot && (toolbarNib == null || displayTool == Tool.SPEED)) {
        when (displayTool) {
            Tool.PEN -> R.drawable.pen_tool_pen
            Tool.SPEED -> R.drawable.pen_tool_speed
            Tool.LASER -> R.drawable.pen_tool_laser
            Tool.STAMP -> R.drawable.pen_tool_stamp
            else -> 0
        }
    } else 0
    // These masks are toolbar-only overlays, each traced to its own 500px source artwork.
    // Their translucent white alpha preserves the original grain, bristle lines and metallic shading.
    val nibMaskResource = when (displayTool) {
        Tool.PEN -> R.drawable.toolbar_marker_nib_mask
        Tool.CALLIGRAPHY -> R.drawable.toolbar_calligraphy_nib_mask
        Tool.TAPER -> R.drawable.toolbar_taper_nib_mask
        Tool.HIGHLIGHTER -> R.drawable.toolbar_highlighter_nib_mask
        else -> 0
    }
    val nibMask: androidx.compose.ui.graphics.painter.Painter? =
        if (nibMaskResource != 0) bitmapPainterResource(nibMaskResource) else null
    val nibColor = editor.toolConfig(displayTool).colorOverride?.toComposeColor()
        ?: editor.hostToolbarColors.getOrNull(editor.hostActiveColorIndex)?.toComposeColor()
        ?: androidx.compose.ui.graphics.Color.Black
    val stampGlyph: String? = null
    Box {
        // Key the painter creation itself to the active pen, not just the Image node.
        // This prevents a remembered bitmap painter from briefly retaining the previous
        // pen artwork while the selected style changes.
        androidx.compose.runtime.key(displayTool, toolbarPenArtwork) {
            val image = when {
                customToolbarArtwork != 0 -> bitmapPainterResource(customToolbarArtwork, preserveColor = true)
                toolbarPenArtwork != 0 -> if (displayTool == Tool.STAMP) bitmapPainterResource(toolbarPenArtwork) else painterResource(toolbarPenArtwork)
                else -> null
            }
            val imageSize = if (toolbarPenArtwork != 0 && image != null) LocalBar.current.icon * 1.48f else null
            ToolbarIcon(
                displayIcon,
                if (tool == Tool.SHAPE && editor.hostBucketFillArmed) "Bucket fill" else stringResource(displayTool.labelRes),
                active = armed,
                glideKey = displayTool,
                hint = if ((armed || editor.tool == tool) && configurable) stringResource(R.string.tip_tap_for_settings) else null,
                shortcut = PAGED_TOOL_KEYS[displayTool],
                image = image,
                imageSize = imageSize,
                nibMask = nibMask,
                nibColor = nibColor,
                toolbarNib = toolbarNib,
                stampGlyph = stampGlyph,
                iconScale = when (tool) {
                    Tool.SELECT -> 1.30f
                    Tool.PAN, Tool.ERASER, Tool.SHAPE, Tool.LASSO -> 1.28f
                    else -> 1.12f
                },
                iconTint = when {
                    // Auto Shape's line icon is defined with a white source stroke; recolour
                    // only its toolbar instance to match the black shape glyphs.
                    tool == Tool.SHAPE && editor.hostShapeRecognitionEnabled ->
                        androidx.compose.ui.graphics.Color(0xFF17191C)
                    // These artwork assets contain their own graphite, silver and gold
                    // colours; preserve them rather than applying one flat tint.
                    tool == Tool.SELECT || tool == Tool.ERASER || tool == Tool.LASSO ||
                        tool == Tool.SHAPE || tool == Tool.PAN -> androidx.compose.ui.graphics.Color.Unspecified
                    displayTool.isStroke -> nibColor
                    else -> null
                },
            ) {
                if ((armed || editor.tool == tool) && configurable) {
                    setConfigForTool(if (penFamilySlot) Tool.PEN else if (tool == Tool.SELECT && editor.tool == Tool.LASSO) Tool.LASSO else popupTool)
                } else {
                    editor.selectTool(if (penFamilySlot) editor.lastPenTool else tool)
                    setConfigForTool(null)
                }
            }
        }
        val penPanelOpen = penFamilySlot && configForTool == Tool.PEN
        if (penPanelOpen || configForTool == popupTool || (tool == Tool.SELECT && configForTool == Tool.LASSO)) {
            when {
                penPanelOpen -> ToolConfigPopup(editor, popupTool, onSelectTool = { next -> editor.selectTool(next) }) { setConfigForTool(null) }
                popupTool == Tool.SHAPE -> ShapeConfigPopup(editor) { setConfigForTool(null) }
                popupTool == Tool.TABLE -> TableConfigPopup(editor) { setConfigForTool(null) }
                popupTool == Tool.ERASER -> EraserConfigPopup(editor) { setConfigForTool(null) }
                popupTool == Tool.SELECT || popupTool == Tool.LASSO -> SelectConfigPopup(
                    editor,
                    configForTool ?: popupTool,
                    onSelectTool = { editor.selectTool(it); setConfigForTool(null) },
                ) { setConfigForTool(null) }
                popupTool == Tool.TEXT -> TextToolConfigPopup(editor) { setConfigForTool(null) }
                popupTool == Tool.MARKUP -> MarkupToolPopup(editor) { setConfigForTool(null) }
                popupTool == Tool.TAPE -> TapeConfigPopup(editor) { setConfigForTool(null) }
                else -> ToolConfigPopup(editor, popupTool, onSelectTool = { editor.selectTool(it); setConfigForTool(it) }) { setConfigForTool(null) }
            }
        }
    }
}

/** The single keys that arm a tool in a note (see [Editor.handleKeyDown]). */
private val PAGED_TOOL_KEYS = mapOf(
    Tool.PEN to "P",
    Tool.CALLIGRAPHY to "C",
    Tool.SPEED to "V",
    Tool.HIGHLIGHTER to "H",
    Tool.ERASER to "E",
    Tool.SELECT to "V",
    Tool.LASSO to "L",
    Tool.SHAPE to "S",
    Tool.TEXT to "T",
)

/** Renames the open note: a small prefilled text field; the ".xnote" suffix is implicit. */
@Composable
private fun RenameDialog(initial: String, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(initial) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rename_note)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                singleLine = true,
                modifier = Modifier.focusRequester(focus),
            )
        },
        confirmButton = {
            TextButton(onClick = { if (text.isBlank()) onDismiss() else onConfirm(text) }) { Text(stringResource(R.string.rename)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}

/** Opens the page-styles popup (paper colour + ruling) for the document and the current page. */
@Composable
private fun StylesButton(editor: Editor, onImportTemplate: () -> Unit) {
    var open by remember { mutableStateOf(false) }
    PrewarmTemplateThumbs(editor, open)
    Box {
        ToolbarIcon(XnotesIcons.sliders, stringResource(R.string.toolbar_styles)) { open = true }
        if (open) StylesPopup(editor, onImportTemplate) { open = false }
    }
}

/** Opens the page-margins popup (extra paper on any edge, for the document or the current page). */
@Composable
private fun MarginsButton(editor: Editor) {
    var open by remember { mutableStateOf(false) }
    Box {
        ToolbarIcon(XnotesIcons.margins, stringResource(R.string.toolbar_margins)) { open = true }
        if (open) MarginsPopup(editor) { open = false }
    }
}

/** Opens the view menu (viewing mode, scroll direction, free movement, PDF filters, rotation, scrollbar). */
@Composable
private fun ViewButton(editor: Editor) {
    var open by remember { mutableStateOf(false) }
    Box {
        ToolbarIcon(XnotesIcons.view, stringResource(R.string.toolbar_view)) { open = true }
        if (open) ViewMenuPopup(editor) { open = false }
    }
}

private const val SELECT_FADE_MS = 105

/**
 * The armed-tool circle of one bar, drawn once behind the row so it can glide from the old tool to
 * the new one. Tool buttons report their centres here and the row paints the circle.
 */
internal class ToolGlide {
    val centers = mutableStateMapOf<Any, Offset>()
    var row: LayoutCoordinates? = null
}

internal val LocalToolGlide = staticCompositionLocalOf<ToolGlide?> { null }

/** One hop of the glide along the bar: where it set out from and is headed, and how far it may stretch. */
private class GlideTrip {
    var from = 0f
    var to = 0f
    /** Where the circle sits across the bar. */
    var across = 0f
    var stretch = 0f
    /** Stretch left over from a hop cut short, let go of over the new one. */
    var carry = 0f

    /** Where the circle's centre is at [t] of the way: eased in and out along a half cosine. */
    fun x(t: Float) = from + (to - from) * (1 - cos(PI * t).toFloat()) / 2

    /** How drawn out it is at [t]: in step with its speed, so it swells and settles smoothly. */
    fun drawnOut(t: Float) = stretch * sin(PI * t).toFloat() + carry * (1 + cos(PI * t).toFloat()) / 2
}

/**
 * Paints [glide]'s circle under the button keyed [armed]. On a change it eases across to the new
 * tool, drawn out in proportion to its speed: the stretch builds slowly, peaks midway and gathers
 * back into a circle as it lands.
 */
@Composable
internal fun Modifier.toolGlide(glide: ToolGlide, armed: Any?): Modifier =
    onPlaced { glide.row = it }

private val GLIDE_MAX_STRETCH = 48.dp
private const val GLIDE_REACH_DP = 120f
private const val GLIDE_LEAD = 0.65f
private const val GLIDE_MS_PER_DP = 0.35f
private const val GLIDE_BASE_MS = 55f
private const val GLIDE_MAX_MS = 180

/**
 * A toolbar button, named by a tooltip when the pen hovers it. With a [glideKey] it is one of the
 * bar's tools and its selection is the bar's gliding circle; otherwise [active] fades in a circle
 * of its own.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ToolbarIcon(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean = false,
    enabled: Boolean = true,
    glideKey: Any? = null,
    hint: String? = null,
    shortcut: String? = null,
    image: androidx.compose.ui.graphics.painter.Painter? = null,
    nibMask: androidx.compose.ui.graphics.painter.Painter? = null,
    nibColor: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Black,
    toolbarNib: ImageVector? = null,
    stampGlyph: String? = null,
    iconTint: androidx.compose.ui.graphics.Color? = null,
    iconScale: Float = 1.12f,
    imageSize: androidx.compose.ui.unit.Dp? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val bar = LocalBar.current
    val toolbarIslands = LocalToolbarIslands.current
    val glide = if (glideKey != null) LocalToolGlide.current else null
    // The Note 3 reference uses dark, fully legible glyphs on raised porcelain keys.
    val activeInk = androidx.compose.ui.graphics.Color(0xFF252525)
    val tint by animateColorAsState(
        if (active) activeInk else androidx.compose.ui.graphics.Color(0xFF30343A),
        tween(if (glide != null) 2 * SELECT_FADE_MS else SELECT_FADE_MS), label = "toolTint",
    )
    if (glide != null) DisposableEffect(glide, glideKey) { onDispose { glide.centers.remove(glideKey) } }
    // No ripple: the circle is the feedback, and a white flash over it reads as a glitch.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // Keep press feedback short and restrained: a slow spring on every toolbar tap
    // makes controls feel as though they hesitate before responding.
    val press by animateFloatAsState(if (pressed) 0.97f else 1f, tween(85), label = "toolPress")
    Tooltip(contentDescription, hint = hint, shortcut = shortcut) {
        val selectedLift by animateFloatAsState(
            if (active) 1f else 0f,
            tween(190),
            label = "toolSelectedLift",
        )
        val selectedScale by animateFloatAsState(
            if (active) 1.055f else 1f,
            tween(190),
            label = "toolSelectedScale",
        )
        Box(
            Modifier
                .size(bar.button)
                .zIndex(if (active) 2f else 0f)
                .graphicsLayer {
                    scaleX = press * selectedScale
                    scaleY = press * selectedScale
                    translationY = (-10.dp.toPx() * selectedLift) + if (pressed) 1.2f else 0f
                }
                .then(
                if (onLongClick == null) {
                    Modifier.clickable(interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
                } else {
                    Modifier.combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = enabled,
                        role = Role.Button,
                        onClick = onClick,
                        onLongClick = onLongClick,
                    )
                },
            ),
            contentAlignment = Alignment.Center,
        ) {
            val keyShape = RoundedCornerShape(9.dp)
            Box(
                Modifier
                    // Every control gets its own softly bevelled square key. The active
                    // key grows slightly and rises clear of the shared bottom tray.
                    .size(if (active) bar.button - 1.dp else bar.button - 3.dp)
                    .shadow(if (active) 9.dp else 3.dp, keyShape, clip = false)
                    .background(
                        Brush.verticalGradient(
                            if (active) listOf(
                                androidx.compose.ui.graphics.Color.White,
                                androidx.compose.ui.graphics.Color(0xFFF7F7F7),
                                androidx.compose.ui.graphics.Color(0xFFE0E2E5),
                            ) else listOf(
                                androidx.compose.ui.graphics.Color(0xFFFCFCFC),
                                androidx.compose.ui.graphics.Color(0xFFF0F0F0),
                                androidx.compose.ui.graphics.Color(0xFFE2E2E2),
                            ),
                        ),
                        keyShape,
                    )
                    .border(
                        1.dp,
                        Brush.verticalGradient(
                            if (active) listOf(
                                androidx.compose.ui.graphics.Color.White,
                                androidx.compose.ui.graphics.Color(0xFFD7DCE1),
                            ) else listOf(
                                androidx.compose.ui.graphics.Color.White,
                                androidx.compose.ui.graphics.Color(0xFFC9CED3),
                            ),
                        ),
                        keyShape,
                    )
                    .then(
                        if (glide == null || glideKey == null) Modifier
                        else Modifier.onGloballyPositioned { c ->
                            glide.row?.let { glide.centers[glideKey] = it.localPositionOf(c, Offset(c.size.width / 2f, c.size.height / 2f)) }
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (toolbarNib != null && image != null) {
                    // Speed keeps its metallic source artwork. This transparent, matching-
                    // aspect overlay colours only the nib and leaves the breather hole,
                    // reflective shading and the barrel visible underneath.
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        Image(
                            painter = image,
                            contentDescription = contentDescription,
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = imageSize?.let { Modifier.size(it) } ?: Modifier.fillMaxSize(),
                        )
                        val overlayWidth = imageSize ?: (bar.icon * 1.48f)
                        Icon(
                            toolbarNib,
                            contentDescription = null,
                            tint = nibColor.copy(alpha = 0.62f),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .size(width = overlayWidth, height = overlayWidth * (352f / 256f)),
                        )
                    }
                } else if (toolbarNib != null) {
                    // Dedicated Note 3 nib silhouettes colour only the nib; the full
                    // selector artwork remains exclusive to the Pen Panel.
                    Icon(
                        toolbarNib,
                        contentDescription = contentDescription,
                        tint = nibColor,
                        modifier = Modifier.size(bar.icon * 1.48f),
                    )
                } else if (image == null && nibMask != null) {
                    // Optional masked-nib fallback for pen artwork that does not have a dedicated bitmap.
                    Image(
                        nibMask,
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Fit,
                        colorFilter = ColorFilter.tint(nibColor, BlendMode.SrcIn),
                        modifier = Modifier.size(bar.icon * 1.38f),
                    )
                } else if (image != null && glideKey == null) {
                    // Supplied toolbar PNGs are complete icon artwork, not pen-panel crops.
                    // Fit the entire bitmap inside the key so rounded corners and lower edges
                    // remain visible, especially on the taller page-navigation controls.
                    Image(
                        painter = image,
                        contentDescription = contentDescription,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else if (image == null && glideKey !in setOf<Any>(
                    Tool.PEN, Tool.CALLIGRAPHY, Tool.SPEED, Tool.TAPER, Tool.LASER,
                    Tool.STAMP, Tool.HIGHLIGHTER, Tool.ERASER, Tool.PAN, Tool.SELECT, Tool.LASSO,
                )) {
                    Icon(icon, contentDescription = contentDescription, tint = iconTint ?: tint, modifier = Modifier.size(bar.icon * iconScale))
                    if (glideKey == Tool.ERASER) {
                        Text(
                            "Eraser",
                            color = androidx.compose.ui.graphics.Color.White,
                            fontSize = 5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.Center).graphicsLayer { rotationZ = -45f },
                        )
                    }
                } else {
                    // The toolbar gets its own close crop of the selected pen artwork: show the
                    // nib and a little neck/body instead of shrinking the entire pen-panel drawing.
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        image?.let { toolbarImage ->
                            Image(
                                painter = toolbarImage,
                                contentDescription = contentDescription,
                                // The toolbar shows only the nib end of the pen illustration.
                                // Crop aggressively instead of fitting the entire pen-panel graphic.
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter,
                                modifier = imageSize?.let { Modifier.size(it) } ?: Modifier.fillMaxSize(),
                            )
                        }
                        if (nibMask != null) {
                            Image(
                                painter = nibMask,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter,
                                colorFilter = ColorFilter.tint(nibColor, BlendMode.SrcIn),
                                modifier = imageSize?.let { Modifier.size(it) } ?: Modifier.fillMaxSize(),
                            )
                        }
                        // Show one selected stamp glyph on the main stamp face.
                        // Do not paint white cover patches or duplicate glyph previews.
                        if (!stampGlyph.isNullOrBlank() && glideKey == Tool.STAMP) {
                            val stampArtSize = imageSize ?: (bar.button - 3.dp)
                            val glyphSize = (stampArtSize.value * 0.34f).sp
                            Box(
                                Modifier.align(Alignment.TopCenter)
                                    .offset(y = -stampArtSize * 0.20f)
                                    .size(stampArtSize * 0.46f),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(stampGlyph, fontSize = glyphSize, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Closes this pane of a split, leaving the other one to fill the window. Shown on both toolbars. */
@Composable
internal fun ClosePaneButton(onClose: () -> Unit) {
    Rule()
    ToolbarIcon(XnotesIcons.close, stringResource(R.string.close_pane), onClick = onClose)
}

/** A toolbar ink swatch; given a [drag] host and its [ink], it can also be pulled off the bar onto the page to fill. */
@Composable
internal fun Swatch(
    color: androidx.compose.ui.graphics.Color,
    active: Boolean,
    drag: ColorDropHost? = null,
    ink: Rgba? = null,
    onClick: () -> Unit,
) {
    val bar = LocalBar.current
    Box(
        modifier = Modifier
            .then(if (bar.vertical) Modifier.padding(vertical = 3.dp) else Modifier.padding(horizontal = 3.dp))
            .size(bar.swatch)
            .then(if (drag != null && ink != null) Modifier.colorDragSource(drag, ink, bar.vertical) else Modifier)
            // The selection ring is white on a dark theme and black on a light one, so it shows whatever the swatch.
            .then(if (active) Modifier.border(2.dp, if (LocalPalette.current.isDark) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color.Black, CircleShape) else Modifier)
            .padding(4.dp)
            .clip(CircleShape)
            .background(color)
            .clickable(onClick = onClick),
    )
}

@Composable
internal fun Label(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = LocalPalette.current.textDim.toComposeColor(),
        fontSize = LocalBar.current.label,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(horizontal = 4.dp),
    )
}

@Composable
internal fun Separator() {
    Box(Modifier.padding(if (LocalBar.current.vertical) PaddingValues(vertical = 4.dp) else PaddingValues(horizontal = 4.dp))) { Rule() }
}

/** A hairline across the bar. */
@Composable
private fun Rule() {
    val bar = LocalBar.current
    Box(
        Modifier
            .then(if (bar.vertical) Modifier.height(1.dp).width(bar.rule) else Modifier.width(1.dp).height(bar.rule))
            .background(LocalPalette.current.border.toComposeColor()),
    )
}

/** "3 / 12" along the bar; down a side rail, where that is too wide, the two numbers stack. */
@Composable
private fun PageCounter(current: Int, count: Int, modifier: Modifier) {
    if (!LocalBar.current.vertical) {
        Box(modifier.size(LocalBar.current.button), contentAlignment = Alignment.Center) {
            bitmapPainterResource(R.drawable.toolbar_sidebar, preserveColor = true)?.let { overviewPainter ->
                Image(
                    overviewPainter,
                    contentDescription = "Page overview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Text(
                current.toString(),
                color = androidx.compose.ui.graphics.Color(0xFF202020),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp),
            )
        }
        return
    }
    Column(modifier.padding(vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Label("$current")
        Rule()
        Label("$count")
    }
}

@Composable
private fun NoteInsertMenu(editor: Editor, onInsertImage: () -> Unit, onTakePhoto: () -> Unit, onImagePage: () -> Unit, onAddStickers: () -> Unit, onInsertAudio: () -> Unit, onRecordAudio: () -> Unit) {
    var stickersOpen by remember { mutableStateOf(false) }
    var linkOpen by remember { mutableStateOf(false) }
    InsertButton(
        owner = editor,
        imageRows = listOf(
            InsertRow(XnotesIcons.image, stringResource(R.string.insert_image_ellipsis)) { onInsertImage() },
            InsertRow(XnotesIcons.camera, stringResource(R.string.take_photo)) { onTakePhoto() },
            InsertRow(XnotesIcons.page, stringResource(R.string.image_as_page)) { onImagePage() },
            InsertRow(XnotesIcons.paste, stringResource(R.string.paste_image)) { editor.pasteImage() },
            InsertRow(XnotesIcons.sticker, stringResource(R.string.stickers), more = true) { stickersOpen = true },
        ),
        onAudioFromFile = onInsertAudio,
        onRecord = onRecordAudio,
        linkRows = if (editor.browseRoot == null) emptyList() else listOf(
            InsertRow(XnotesIcons.link, stringResource(R.string.add_link_to_document)) { linkOpen = true },
        ),
    ) {
        if (stickersOpen) StickersMenu(editor, onAddStickers) { stickersOpen = false }
        if (linkOpen) DocumentLinkDialog(editor, onDismiss = { linkOpen = false }) { path, label ->
            linkOpen = false
            editor.insertDocumentLink(path, label)
        }
    }
}

/**
 * The sticker library popup: a grid of saved images that insert with one tap, so a
 * recurring image never needs the gallery round trip. Stickers live on disk (see
 * [Editor.stickers]); each tile decodes its own small preview off the main thread.
 */
@Composable
private fun StickersMenu(editor: Editor, onAddStickers: () -> Unit, onDismiss: () -> Unit) {
    val palette = LocalPalette.current
    DropdownMenu(expanded = true, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.add_stickers)) },
            leadingIcon = { Icon(XnotesIcons.plus, contentDescription = null, modifier = Modifier.size(18.dp)) },
            onClick = onAddStickers,
        )
        if (editor.stickers.isEmpty()) {
            Text(
                stringResource(R.string.no_stickers),
                color = palette.textDim.toComposeColor(),
                fontSize = 13.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
        } else {
            // Both dimensions must be fixed: the menu measures its content by intrinsics, which a
            // lazy grid cannot answer (it crashes) — a fixed size short-circuits the query.
            val rows = ((editor.stickers.size + 2) / 3).coerceAtMost(3)
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .width(72.dp * 3 + 6.dp * 2)
                    .height(72.dp * rows + 6.dp * (rows - 1)),
            ) {
                items(editor.stickers, key = { it.name }) { file ->
                    StickerTile(
                        file = file,
                        onInsert = { editor.insertSticker(file); onDismiss() },
                        onRemove = { editor.removeSticker(file) },
                    )
                }
            }
            Text(
                stringResource(R.string.stickers_hint),
                color = palette.textDim.toComposeColor(),
                fontSize = 11.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StickerTile(file: java.io.File, onInsert: () -> Unit, onRemove: () -> Unit) {
    val palette = LocalPalette.current
    val thumbPx = with(LocalDensity.current) { 72.dp.roundToPx() }
    val thumb by produceState<ImageBitmap?>(null, file) {
        value = withContext(Dispatchers.IO) {
            ImageDecoder.decodeSampledFile(file.path, thumbPx, thumbPx)?.asImageBitmap()
        }
    }
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(MaterialTheme.shapes.small)
            .border(1.dp, palette.border.toComposeColor(), MaterialTheme.shapes.small)
            .combinedClickable(onClick = onInsert, onLongClick = onRemove),
        contentAlignment = Alignment.Center,
    ) {
        thumb?.let {
            Image(
                bitmap = it,
                contentDescription = stringResource(R.string.sticker),
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(3.dp),
            )
        }
    }
}

@Composable
private fun FitMenu(editor: Editor) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        ToolbarIcon(XnotesIcons.fit, stringResource(R.string.toolbar_fit)) { expanded = true }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text(stringResource(R.string.fit_page)) }, onClick = { editor.fitPage(); expanded = false })
            DropdownMenuItem(text = { Text(stringResource(R.string.fit_width)) }, onClick = { editor.fitWidth(); expanded = false })
            DropdownMenuItem(text = { Text(stringResource(R.string.fit_height)) }, onClick = { editor.fitHeight(); expanded = false })
        }
    }
}

