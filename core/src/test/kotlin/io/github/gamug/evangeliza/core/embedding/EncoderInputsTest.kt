package io.github.gamug.evangeliza.core.embedding

import org.junit.Assert.assertArrayEquals
import org.junit.Test

class EncoderInputsTest {
    @Test
    fun buildsLongIdsMaskOfOnesAndZeroTokenTypes() {
        val inputs = encoderInputs(intArrayOf(0, 17, 250_000))
        assertArrayEquals(longArrayOf(0, 17, 250_000), inputs.inputIds)
        assertArrayEquals(longArrayOf(1, 1, 1), inputs.attentionMask)
        assertArrayEquals(longArrayOf(0, 0, 0), inputs.tokenTypeIds)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsEmptyTokenIds() {
        encoderInputs(IntArray(0))
    }
}
