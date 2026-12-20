package io.github.gamug.evangeliza.indexbuilder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class FloatCosineScanTest {
    private val passages =
        EmbeddedPassages(
            4,
            2,
            floatArrayOf(0f, 1f, 1f, 0f, 0.6f, 0.8f, 0f, 1f)
        )
    private val scan = FloatCosineScan(passages)

    @Test
    fun ordersByScoreDescending() {
        assertEquals(listOf(1, 2, 0), scan.top(floatArrayOf(1f, 0f), 3))
    }

    @Test
    fun tiesGoToTheLowerIndex() {
        assertEquals(listOf(0, 3, 2, 1), scan.top(floatArrayOf(0f, 1f), 4))
    }

    @Test
    fun askingForMoreThanTheCountReturnsEveryRow() {
        assertEquals(4, scan.top(floatArrayOf(1f, 0f), 10).size)
    }

    @Test
    fun rejectsABadDimensionAndASmallN() {
        assertThrows(IllegalArgumentException::class.java) { scan.top(floatArrayOf(1f), 1) }
        assertThrows(IllegalArgumentException::class.java) {
            scan.top(floatArrayOf(1f, 0f), 0)
        }
    }
}
