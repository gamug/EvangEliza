package io.github.gamug.evangeliza.core.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TopKTest {
    private fun vectors(scales: FloatArray) = HeapInt8Vectors(ByteArray(scales.size * 2), scales, 2)

    private fun uniform(count: Int) = vectors(FloatArray(count) { 1f })

    @Test
    fun returnsHighestScoresBestFirst() {
        val dots = intArrayOf(5, 90, 12, 90 - 1, 40, 3, 77)
        val hits = TopK.select(dots, uniform(dots.size), 1f, 3)
        assertEquals(listOf(1, 3, 6), hits.map { it.index })
        assertEquals(90f, hits[0].score, 0f)
    }

    @Test
    fun equalScoresKeepLowerIndexFirst() {
        val dots = IntArray(8) { 4 }
        val hits = TopK.select(dots, uniform(8), 1f, 3)
        assertEquals(listOf(0, 1, 2), hits.map { it.index })
    }

    @Test
    fun kAboveCountReturnsAll() {
        val hits = TopK.select(intArrayOf(2, 9, 4), uniform(3), 1f, 50)
        assertEquals(listOf(1, 2, 0), hits.map { it.index })
    }

    @Test
    fun rejectsNonPositiveK() {
        assertThrows(IllegalArgumentException::class.java) {
            TopK.select(intArrayOf(1), uniform(1), 1f, 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            TopK.select(intArrayOf(1, 2), uniform(1), 1f, 1)
        }
    }

    @Test
    fun appliesPerVectorScales() {
        val vectors = vectors(floatArrayOf(0.1f, 1f))
        val hits = TopK.select(intArrayOf(100, 20), vectors, 0.5f, 2)
        assertEquals(listOf(1, 0), hits.map { it.index })
        assertEquals(10f, hits[0].score, 1e-4f)
        assertEquals(5f, hits[1].score, 1e-4f)
    }
}
