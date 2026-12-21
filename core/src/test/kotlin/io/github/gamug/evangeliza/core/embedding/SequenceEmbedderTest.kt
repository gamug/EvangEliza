package io.github.gamug.evangeliza.core.embedding

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SequenceEmbedderTest {
    private val dimension = PinnedEncoder.DIMENSION

    private class FakeSession(
        override val inputNames: Set<String> = PinnedEncoder.INPUT_NAMES,
        val state: (Int) -> HiddenState = { tokens ->
            HiddenState(
                longArrayOf(1, tokens.toLong(), PinnedEncoder.DIMENSION.toLong()),
                FloatArray(tokens * PinnedEncoder.DIMENSION) { 1f }
            )
        }
    ) : EncoderSession {
        var lastInputs: Map<String, LongArray>? = null
        var lastTokenCount: Int = -1

        override fun run(inputs: Map<String, LongArray>, tokenCount: Int): HiddenState {
            lastInputs = inputs
            lastTokenCount = tokenCount
            return state(tokenCount)
        }

        override fun close() = Unit
    }

    private fun hiddenFor(tokens: Int, row: (Int) -> Float): HiddenState = HiddenState(
        longArrayOf(1, tokens.toLong(), dimension.toLong()),
        FloatArray(tokens * dimension) {
            row(it / dimension) * (if (it % dimension == 0) 1f else 0f)
        }
    )

    @Test
    fun embedReturnsMaskedMeanPooledUnitVector() {
        val session = FakeSession(state = { hiddenFor(it) { token -> 2f + token } })
        val result = SequenceEmbedder(session).embed(intArrayOf(5, 6, 7))
        assertEquals(dimension, result.size)
        assertEquals(1f, result[0], 1e-6f)
        assertEquals(1.0, result.sumOf { (it * it).toDouble() }, 1e-6)
    }

    @Test
    fun embedPassesPinnedNamesIdsMaskAndTypes() {
        val session = FakeSession()
        SequenceEmbedder(session).embed(intArrayOf(5, 6, 7))
        val inputs = checkNotNull(session.lastInputs)
        assertEquals(PinnedEncoder.INPUT_NAMES, inputs.keys)
        assertArrayEquals(longArrayOf(5, 6, 7), inputs[PinnedEncoder.INPUT_IDS])
        assertArrayEquals(longArrayOf(1, 1, 1), inputs[PinnedEncoder.ATTENTION_MASK])
        assertArrayEquals(longArrayOf(0, 0, 0), inputs[PinnedEncoder.TOKEN_TYPE_IDS])
        assertEquals(3, session.lastTokenCount)
    }

    @Test
    fun rejectsSessionWithUnexpectedInputNames() {
        val session = FakeSession(inputNames = setOf("input_ids", "attention_mask"))
        assertThrows(IllegalStateException::class.java) { SequenceEmbedder(session) }
    }

    @Test
    fun rejectsUnexpectedOutputShape() {
        val shapes =
            listOf(
                longArrayOf(2, 3, dimension.toLong()),
                longArrayOf(1, 4, dimension.toLong()),
                longArrayOf(1, 3, 128)
            )
        for (shape in shapes) {
            val session =
                FakeSession(state = { HiddenState(shape, FloatArray(3 * dimension) { 1f }) })
            val embedder = SequenceEmbedder(session)
            assertThrows(IllegalStateException::class.java) { embedder.embed(intArrayOf(1, 2, 3)) }
        }
    }

    @Test
    fun rejectsWrongValueCount() {
        val session =
            FakeSession(
                state = {
                    HiddenState(longArrayOf(1, 3, dimension.toLong()), FloatArray(dimension))
                }
            )
        assertThrows(IllegalStateException::class.java) {
            SequenceEmbedder(session).embed(intArrayOf(1, 2, 3))
        }
    }

    @Test
    fun rejectsEmptyTokenIds() {
        val embedder = SequenceEmbedder(FakeSession())
        assertThrows(IllegalArgumentException::class.java) { embedder.embed(IntArray(0)) }
    }
}
