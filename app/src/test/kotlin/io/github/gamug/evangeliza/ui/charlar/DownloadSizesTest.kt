package io.github.gamug.evangeliza.ui.charlar

import org.junit.Assert.assertEquals
import org.junit.Test

private const val RV_1909_BYTES = 12_205_312L
private const val RV_1858_BYTES = 3_137_408L

class DownloadSizesTest {
    @Test
    fun theTwoIndexSizesRoundToWholeMegabytes() {
        assertEquals("12", approxMegabytes(RV_1909_BYTES))
        assertEquals("3", approxMegabytes(RV_1858_BYTES))
    }

    @Test
    fun belowTenMegabytesOneDecimalIsShownAndAboveNoneIs() {
        assertEquals("12", megabytes(RV_1909_BYTES))
        assertEquals("3,1", megabytes(RV_1858_BYTES))
        assertEquals("4,8", megabytes(4_800_000L))
        assertEquals("0,0", megabytes(0L))
    }

    @Test
    fun theRoundingBoundaries() {
        assertEquals("0,0", megabytes(49_999L))
        assertEquals("0,1", megabytes(50_000L))
        assertEquals("9,9", megabytes(9_949_999L))
        assertEquals("10", megabytes(9_950_000L))
        assertEquals("10", megabytes(9_960_000L))
    }

    @Test
    fun thePercentIsRoundedDownAndLimited() {
        assertEquals(0, percent(10L, 0L))
        assertEquals(100, percent(200L, 100L))
        assertEquals(39, percent(399L, 1_000L))
        assertEquals(99, percent(999L, 1_000L))
        assertEquals(100, percent(1_000L, 1_000L))
        assertEquals(0, percent(-5L, 100L))
    }
}
