package com.xnotes.core.history

import com.xnotes.core.model.Rgba
import com.xnotes.core.tools.Tool
import com.xnotes.core.tools.ToolConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class PenLookTest {
    @Test fun changingNibKeepsStrokeColourAndWidth() {
        val original = PenLook(Tool.PEN, ToolConfig(baseWidth = 7.0, rgba = Rgba(12, 34, 56, 177)))
        val changed = original.asPen(Tool.TAPER)
        assertEquals(Tool.TAPER, changed.tool)
        assertEquals(7.0, changed.config.baseWidth, 0.0)
        assertEquals(Rgba(12, 34, 56, 177), changed.config.rgba)
        assertEquals(Tool.TAPER, original.tool.let { Tool.PEN }.let { original.asPen(Tool.TAPER).tool })
    }
}
