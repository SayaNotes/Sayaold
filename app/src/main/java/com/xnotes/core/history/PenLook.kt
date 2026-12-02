package com.xnotes.core.history

import com.xnotes.core.model.CanvasItem
import com.xnotes.core.model.Page
import com.xnotes.core.model.Stroke
import com.xnotes.core.tools.Tool
import com.xnotes.core.tools.ToolConfig
import com.xnotes.core.tools.ToolDefaults

/** The pen family and its complete per-stroke configuration. */
data class PenLook(val tool: Tool, val config: ToolConfig) {
    fun asPen(pen: Tool): PenLook {
        if (pen == tool) return this
        val nib = ToolDefaults.configFor(pen)
        return PenLook(pen, config.copy(
            pressureEnabled = nib.pressureEnabled,
            pressureMinFactor = nib.pressureMinFactor,
            directionStrength = nib.directionStrength,
            speedStrength = nib.speedStrength,
            taperEnabled = nib.taperEnabled,
            taperMinFactor = nib.taperMinFactor,
            neon = config.neon && pen != Tool.DASHED,
        ))
    }
}

/** One undoable change to one or more selected pen strokes. */
class RestylePens(private val entries: List<Entry>) : Command {
    data class Entry(val stroke: Stroke, val before: PenLook, val after: PenLook)
    private fun apply(look: (Entry) -> PenLook) {
        entries.forEach { entry ->
            val next = look(entry)
            entry.stroke.tool = next.tool
            entry.stroke.config = next.config
            entry.stroke.invalidate()
        }
    }
    override fun redo() = apply { it.after }
    override fun undo() = apply { it.before }
    override fun touched(locate: (CanvasItem) -> Page?) =
        entries.mapNotNull { entry -> locate(entry.stroke)?.let { it to entry.stroke } }
}
