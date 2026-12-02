package com.xnotes.ui

import com.xnotes.core.model.Rgba
import com.xnotes.core.tools.ShapeConfig
import com.xnotes.core.tools.Tool
import com.xnotes.core.tools.ToolConfig

/**
 * The toolbar's ink swatches, which every colour row that offers them reads through here, so a row
 * in a popup is always the toolbar's own set: the same colours, in the same order, as many as shown.
 */
interface SwatchHost {
    /** Every swatch; the toolbar shows the first [hostToolbarColorCount]. */
    val hostToolbarColors: List<Rgba>
    val hostToolbarColorCount: Int
    val hostRecentColors: List<Rgba>

    /** Recolour swatch [index] everywhere without arming it, live while a picker is open; the ink follows if it is the active one. */
    fun recolorSwatch(index: Int, color: Rgba)

    /** The picker closed: keep the swatch's colour among the recents. */
    fun rememberSwatchColor(index: Int)
}

/** The swatches a colour row shows: the toolbar's, as many as it shows. */
val SwatchHost.shownSwatches: List<Rgba> get() = hostToolbarColors.take(hostToolbarColorCount)

/**
 * What a tool popup needs from whichever editor is open.
 *
 * The popups are the same controls on either surface, so they are the same composables rather than
 * a second set that resembles them. A lookalike drifts: a control added to one, a label reworded, a
 * range widened, and the two stop matching in ways nobody notices until a user does. Taking the few
 * members the popups actually read through an interface is what makes "identical" a property of the
 * code rather than a thing to keep checking.
 */
interface ToolPopupHost : SwatchHost, SwatchStore {
    /** The stored style for [tool], without any live ink colour folded into it. */
    fun toolConfig(tool: Tool): ToolConfig

    /** Apply and persist a tool's style. */
    fun updateToolConfig(tool: Tool, config: ToolConfig)

    /** Apply a drag preview without serializing preferences on every pointer sample. */
    fun previewToolConfig(tool: Tool, config: ToolConfig) = updateToolConfig(tool, config)

    /** The shape tool's style. */
    val hostShapeConfig: ShapeConfig

    /** Whether the dedicated draw-to-recognize mode is active. */
    val hostShapeRecognitionEnabled: Boolean get() = false

    /** Enable/disable draw-to-recognize mode without changing the active pen. */
    fun updateShapeRecognitionEnabled(enabled: Boolean) {}

    /** Arm the last-used regular pen so the user can draw immediately. */
    fun activatePenForShapeRecognition() {}

    fun updateShapeConfig(config: ShapeConfig)

    /** Apply a live shape-style preview without persisting each slider sample. */
    fun previewShapeConfig(config: ShapeConfig) = updateShapeConfig(config)

    /** Horizontal scroll offset of the continuous shape strip, retained when its popup closes. */
    val hostShapePanelScrollOffset: Int get() = 0

    /** Save the shape strip position so reopening the popup returns to the same shape. */
    fun updateShapePanelScrollOffset(offset: Int) {}

    /** Whether the one-shot bucket fill action is armed. */
    val hostBucketFillArmed: Boolean get() = false

    /** Arm or disarm the one-shot bucket fill action from the shape panel. */
    fun setBucketFillArmed(armed: Boolean) {}

    /** The active swatch. */
    val hostActiveColorIndex: Int

    /** Recolour swatch [index] and arm it, live while the picker is open. */
    fun setSwatchColor(index: Int, color: Rgba)

    /** Shape chips and picker pages, by key, that Preferences hides from the shape popup. */
    val hostHiddenShapes: Set<String> get() = emptySet()

    /** The shape popup's pages and chips, by key, in the order Preferences keeps. */
    val hostShapeOrder: List<String> get() = emptyList()

    /** Whether the open note has a PDF, whose text markups the eraser can take. */
    val hostHasPdf: Boolean get() = false

    /** Clear the content of the page/canvas currently being edited as one undoable action. */
    fun clearWholePage()

    /** Peel back every tape in the open note or canvas, or cover them all again. */
    fun setAllTapePeeled(peeled: Boolean)
}
