package com.xnotes.canvas

/** Device-aware memory limits for the page raster cache. */
object CacheBudget {
    const val SCREENS = 12
    const val FLOOR: Long = 64L shl 20
    const val MIN_MB = 64
    const val STEP_MB = 32
    const val MAX_MB = 1024

    fun ceiling(ramBytes: Long): Long = if (ramBytes > 0L) ramBytes / 16L else Long.MAX_VALUE

    fun maxMb(ramBytes: Long): Int {
        if (ramBytes <= 0L) return MAX_MB
        val quarter = (ramBytes / 4L / (1L shl 20)).toInt().coerceIn(MIN_MB, MAX_MB)
        return MIN_MB + (quarter - MIN_MB) / STEP_MB * STEP_MB
    }

    fun automatic(widthPx: Int, heightPx: Int, ceiling: Long = Long.MAX_VALUE): Long =
        (SCREENS * 4L * widthPx.coerceAtLeast(0) * heightPx.coerceAtLeast(0))
            .coerceAtMost(ceiling).coerceAtLeast(FLOOR)
}
