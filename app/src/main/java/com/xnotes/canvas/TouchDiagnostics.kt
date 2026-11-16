package com.xnotes.canvas

import android.view.MotionEvent
import java.util.Locale

/**
 * Opt-in, bounded diagnostic snapshot of Android's raw touch stream.
 *
 * This class never classifies or rejects contacts. It records only the latest event and a few
 * aggregate counters while the existing debug HUD is visible, keeping the normal input path
 * unchanged and avoiding an unbounded MOVE-event log.
 */
internal class TouchDiagnostics {
    private var events = 0L
    private var moveEvents = 0L
    private var maxPointers = 0
    private var lastAction = "—"
    private var lastPointers = "No touch sample yet"
    private var lastAtMs = 0L
    private var lastHistoricalSamples = 0

    fun record(event: MotionEvent) {
        events++
        if (event.actionMasked == MotionEvent.ACTION_MOVE) moveEvents++
        maxPointers = maxOf(maxPointers, event.pointerCount)
        lastAction = actionName(event.actionMasked)
        lastAtMs = event.eventTime
        lastHistoricalSamples = event.historySize

        val details = ArrayList<String>(event.pointerCount)
        for (index in 0 until event.pointerCount) {
            val tool = when (event.getToolType(index)) {
                MotionEvent.TOOL_TYPE_FINGER -> "FINGER"
                MotionEvent.TOOL_TYPE_STYLUS -> "STYLUS"
                MotionEvent.TOOL_TYPE_ERASER -> "ERASER"
                MotionEvent.TOOL_TYPE_MOUSE -> "MOUSE"
                else -> "OTHER"
            }
            details += String.format(
                Locale.US,
                "#%d id%d %s x%.0f y%.0f major%.1f minor%.1f size%.2f pressure%.2f orient%.2f",
                index,
                event.getPointerId(index),
                tool,
                event.getX(index),
                event.getY(index),
                event.getTouchMajor(index),
                event.getTouchMinor(index),
                event.getSize(index),
                event.getPressure(index),
                event.getOrientation(index),
            )
        }
        lastPointers = details.joinToString(" | ")
    }

    fun reportLines(): List<String> = listOf(
        "capture: ON (four-finger tap hides HUD)",
        "events $events   MOVE $moveEvents   max pointers $maxPointers",
        "last: $lastAction   t=$lastAtMs ms   history=$lastHistoricalSamples",
        lastPointers,
        "Compare stylus-only vs palm+tip; check tool type and contact dimensions.",
    )

    private fun actionName(action: Int): String = when (action) {
        MotionEvent.ACTION_DOWN -> "DOWN"
        MotionEvent.ACTION_UP -> "UP"
        MotionEvent.ACTION_MOVE -> "MOVE"
        MotionEvent.ACTION_CANCEL -> "CANCEL"
        MotionEvent.ACTION_POINTER_DOWN -> "POINTER_DOWN"
        MotionEvent.ACTION_POINTER_UP -> "POINTER_UP"
        MotionEvent.ACTION_HOVER_MOVE -> "HOVER_MOVE"
        else -> "ACTION_$action"
    }
}
