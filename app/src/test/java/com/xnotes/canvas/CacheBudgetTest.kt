package com.xnotes.canvas

import org.junit.Assert.assertEquals
import org.junit.Test

class CacheBudgetTest {
    @Test fun automaticBudgetUsesTwelveScreensAndRespectsRamCeiling() {
        assertEquals(12L * 4L * 1200L * 2000L, CacheBudget.automatic(1200, 2000))
        assertEquals(128L shl 20, CacheBudget.automatic(4000, 4000, 128L shl 20))
    }

    @Test fun automaticBudgetHasMinimumFloor() {
        assertEquals(CacheBudget.FLOOR, CacheBudget.automatic(0, 0, 256L shl 20))
    }

    @Test fun manualMaximumIsQuarterOfFourGigabyteDeviceRam() {
        assertEquals(1024, CacheBudget.maxMb(4L shl 30))
    }
}
