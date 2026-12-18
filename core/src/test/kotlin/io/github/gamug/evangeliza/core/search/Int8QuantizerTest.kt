package io.github.gamug.evangeliza.core.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Int8QuantizerTest {
    @Test
    fun largestMagnitudeMapsTo127() {
        val q = Int8Quantizer.quantize(floatArrayOf(0.1f, -0.5f, 0.25f))
        assertEquals(-127, q.values[1].toInt())
        assertEquals(0.5f / 127f, q.scale, 1e-9f)
    }

    @Test
    fun neverProducesMinus128() {
        val q = Int8Quantizer.quantize(FloatArray(300) { if (it % 2 == 0) -3f else 3f * it / 300f })
        assertTrue(q.values.all { it.toInt() >= -127 })
    }

    @Test
    fun dequantizedErrorIsWithinHalfAStep() {
        val vector = FloatArray(384) { (it * 37 % 101 - 50) / 50f }
        val q = Int8Quantizer.quantize(vector)
        for (i in vector.indices) {
            assertEquals(vector[i], q.values[i] * q.scale, q.scale / 2 + 1e-6f)
        }
    }

    @Test
    fun zeroVectorGivesZeroScale() {
        val q = Int8Quantizer.quantize(FloatArray(4))
        assertEquals(0f, q.scale, 0f)
        assertTrue(q.values.all { it.toInt() == 0 })
    }

    @Test
    fun rejectsEmptyOrNonFinite() {
        assertRejected(FloatArray(0))
        assertRejected(floatArrayOf(1f, Float.POSITIVE_INFINITY))
        assertRejected(floatArrayOf(Float.NaN))
    }

    private fun assertRejected(vector: FloatArray) {
        try {
            Int8Quantizer.quantize(vector)
        } catch (expected: IllegalArgumentException) {
            return
        }
        throw AssertionError("expected IllegalArgumentException")
    }
}
