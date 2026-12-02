package com.xnotes.canvas

/**
 * Pure timing for an ephemeral laser trail. The trail remains fully visible until its configured
 * fade time, then fades monotonically to zero. No pulse/blink envelope is applied.
 */
internal object LaserTrailTiming {
    /** Scale the fade to the selected lifetime, with a short minimum and a 1.5 s cap. */
    fun fadeDurationMs(totalDurationMs: Long, maxFadeDurationMs: Long): Long {
        val total = totalDurationMs.coerceAtLeast(0L)
        if (total == 0L) return 0L
        return (total / 3L).coerceAtLeast(500L).coerceAtMost(maxFadeDurationMs.coerceAtLeast(0L)).coerceAtMost(total)
    }

    /** Start fading late enough that the complete trail lifetime equals the selected duration. */
    fun fadeAtMs(penUpAtMs: Long, totalDurationMs: Long, fadeDurationMs: Long): Long {
        val total = totalDurationMs.coerceAtLeast(0L)
        val fade = fadeDurationMs.coerceAtLeast(0L).coerceAtMost(total)
        return penUpAtMs + (total - fade)
    }

    fun alpha(nowMs: Long, fadeAtMs: Long, fadeDurationMs: Long): Double {
        if (nowMs < fadeAtMs) return 1.0
        if (fadeDurationMs <= 0L) return 0.0
        val progress = ((nowMs - fadeAtMs).toDouble() / fadeDurationMs.toDouble()).coerceIn(0.0, 1.0)
        // Smoothstep gives the trail a gentle start and finish instead of a mechanical linear fade.
        val eased = progress * progress * (3.0 - 2.0 * progress)
        return 1.0 - eased
    }

    fun expired(nowMs: Long, fadeAtMs: Long, fadeDurationMs: Long): Boolean =
        nowMs >= fadeAtMs && (fadeDurationMs <= 0L || nowMs - fadeAtMs >= fadeDurationMs)
}
