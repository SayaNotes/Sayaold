package com.xnotes.canvas

/**
 * Pure timing for an ephemeral laser trail. The trail remains fully visible until its configured
 * fade time, then fades monotonically to zero. No pulse/blink envelope is applied.
 */
internal object LaserTrailTiming {
    /** The configured lifetime begins at pen-up; there is deliberately no post-stroke idle grace. */
    fun fadeAt(penUpAtMs: Long, visibleDurationMs: Long): Long =
        penUpAtMs + visibleDurationMs.coerceAtLeast(0L)

    fun alpha(nowMs: Long, fadeAtMs: Long, fadeDurationMs: Long): Double {
        if (nowMs < fadeAtMs) return 1.0
        if (fadeDurationMs <= 0L) return 0.0
        val progress = ((nowMs - fadeAtMs).toDouble() / fadeDurationMs.toDouble()).coerceIn(0.0, 1.0)
        return 1.0 - progress
    }

    fun expired(nowMs: Long, fadeAtMs: Long, fadeDurationMs: Long): Boolean =
        nowMs >= fadeAtMs && (fadeDurationMs <= 0L || nowMs - fadeAtMs >= fadeDurationMs)
}
