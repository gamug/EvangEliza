package io.github.gamug.evangeliza.core.embedding

import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Test

class MeanPoolingTest {
    @Test
    fun averagesOnlyMaskedTokens() {
        val hidden = floatArrayOf(3f, 0f, 100f, 100f, 1f, 0f)
        val pooled = MeanPooling.poolAndNormalize(hidden, longArrayOf(1, 0, 1), 2)
        assertEquals(1f, pooled[0], 1e-6f)
        assertEquals(0f, pooled[1], 1e-6f)
        val shifted = MeanPooling.poolAndNormalize(
            floatArrayOf(1f, 3f, 5f, 7f),
            longArrayOf(1, 1),
            2
        )
        assertEquals(3f / sqrt(34f), shifted[0], 1e-6f)
        assertEquals(5f / sqrt(34f), shifted[1], 1e-6f)
    }

    @Test
    fun returnsUnitLengthVector() {
        val hidden = FloatArray(12) { (it * 7 % 5 - 2).toFloat() + 0.5f }
        val pooled = MeanPooling.poolAndNormalize(hidden, longArrayOf(1, 1, 1), 4)
        assertEquals(1.0, pooled.sumOf { (it * it).toDouble() }, 1e-6)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsSizeMismatch() {
        MeanPooling.poolAndNormalize(FloatArray(5), longArrayOf(1, 1), 3)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMaskWithoutTokens() {
        MeanPooling.poolAndNormalize(FloatArray(4) { 1f }, longArrayOf(0, 0), 2)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsZeroVector() {
        MeanPooling.poolAndNormalize(FloatArray(4), longArrayOf(1, 1), 2)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonFiniteValues() {
        MeanPooling.poolAndNormalize(floatArrayOf(1f, Float.NaN), longArrayOf(1), 2)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonPositiveDimension() {
        MeanPooling.poolAndNormalize(FloatArray(0), longArrayOf(1), 0)
    }
}
