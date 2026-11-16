package com.xnotes.canvas

import android.view.MotionEvent
import java.util.Locale

/**
 * Opt-in, bounded diagnostic snapshot of Android's raw touch stream.
 *
 * This class never classifies or rejects contacts. It retains the last multi-pointer sample and
 * per-pointer aggregates for the current/most recently completed gesture. Capture is only enabled
 * while the existing debug HUD is visible, so the normal input path remains unchanged.
 */
class TouchDiagnostics {
    private data class PointerStats(
        val id: Int,
        val tool: String,
        var samples: Int = 0,
        var maxMajor: Float = 0f,
        var maxMinor: Float = 0f,
        var maxSize: Float = 0f,
        var lastX: Float = 0f,
        var lastY: Float = 0f,
        var lastPressure: Float = 0f,
    )

    private var events = 0L
    private var moveEvents = 0L
    private var maxPointers = 0
    private var lastAction = "—"
    private var lastPointers = "No touch sample yet"
    private var lastMultiPointerSample = "No multi-pointer sample yet"
    private var lastGestureSummary = "No completed gesture yet"
    private var lastAtMs = 0L
    private var lastHistoricalSamples = 0
    private var lastActionPointer = "—"
    private val gesturePointers = linkedMapOf<Int, PointerStats>()

    fun record(event: MotionEvent) {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            gesturePointers.clear()
            lastMultiPointerSample = "No multi-pointer sample yet"
            lastGestureSummary = "Gesture in progress"
        }

        events++
        if (event.actionMasked == MotionEvent.ACTION_MOVE) moveEvents++
        maxPointers = maxOf(maxPointers, event.pointerCount)
        lastAction = actionName(event.actionMasked)
        lastAtMs = event.eventTime
        lastHistoricalSamples = event.historySize
        lastActionPointer = if (event.actionMasked == MotionEvent.ACTION_POINTER_DOWN ||
            event.actionMasked == MotionEvent.ACTION_POINTER_UP
        ) {
            "index=${event.actionIndex} id=${event.getPointerId(event.actionIndex)}"
        } else "—"

        val details = ArrayList<String>(event.pointerCount)
        for (index in 0 until event.pointerCount) {
            val id = event.getPointerId(index)
            val tool = toolName(event.getToolType(index))
            val major = event.getTouchMajor(index)
            val minor = event.getTouchMinor(index)
            val size = event.getSize(index)
            val x = event.getX(index)
            val y = event.getY(index)
            val pressure = event.getPressure(index)

            val stats = gesturePointers.getOrPut(id) { PointerStats(id, tool) }
            stats.samples++
            stats.maxMajor = maxOf(stats.maxMajor, major)
            stats.maxMinor = maxOf(stats.maxMinor, minor)
            stats.maxSize = maxOf(stats.maxSize, size)
            stats.lastX = x
            stats.lastY = y
            stats.lastPressure = pressure

            details += String.format(
                Locale.US,
                "id%d %s x%.0f y%.0f major%.1f minor%.1f size%.2f pressure%.2f orient%.2f",
                id, tool, x, y, major, minor, size, pressure, event.getOrientation(index),
            )
        }
        lastPointers = details.joinToString(" | ")
        if (event.pointerCount > 1) {
            lastMultiPointerSample = "${lastAction} (${event.pointerCount} pointers): ${lastPointers}"
        }

        if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) {
            lastGestureSummary = gesturePointers.values.joinToString(" | ") { stats ->
                String.format(
                    Locale.US,
                    "id%d %s n%d max%.1fx%.1f size%.2f last(%.0f,%.0f) p%.2f",
                    stats.id, stats.tool, stats.samples, stats.maxMajor, stats.maxMinor,
                    stats.maxSize, stats.lastX, stats.lastY, stats.lastPressure,
                )
            }.ifEmpty { "No pointer samples" }
        }
    }

    fun reportLines(): List<String> = listOf(
        "capture: ON (four-finger tap hides HUD)",
        "events $events   MOVE $moveEvents   max pointers $maxPointers",
        "last: $lastAction   t=$lastAtMs ms   history=$lastHistoricalSamples",
        "action pointer: $lastActionPointer",
        "last pointers: $lastPointers",
        "last multi: $lastMultiPointerSample",
        "gesture stats: $lastGestureSummary",
        "Compare pointer IDs and contact sizes; all contacts are reported separately.",
    )

    private fun toolName(toolType: Int): String = when (toolType) {
        MotionEvent.TOOL_TYPE_FINGER -> "FINGER"
        MotionEvent.TOOL_TYPE_STYLUS -> "STYLUS"
        MotionEvent.TOOL_TYPE_ERASER -> "ERASER"
        MotionEvent.TOOL_TYPE_MOUSE -> "MOUSE"
        else -> "OTHER"
    }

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
