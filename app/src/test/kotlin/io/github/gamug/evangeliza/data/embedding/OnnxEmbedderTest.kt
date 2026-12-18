package io.github.gamug.evangeliza.data.embedding

import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class OnnxEmbedderTest {
    private val dispatcher = Dispatchers.Unconfined
    private val dimension = PinnedEncoder.DIMENSION

    private fun hiddenFor(tokens: Int, row: (Int) -> Float): HiddenState = HiddenState(
        longArrayOf(1, tokens.toLong(), dimension.toLong()),
        FloatArray(tokens * dimension) {
            row(it / dimension) *
                (if (it % dimension == 0) 1f else 0f)
        }
    )

    @Test
    fun embedReturnsMaskedMeanPooledUnitVector() {
        val session = FakeEncoderSession(state = { hiddenFor(it) { token -> 2f + token } })
        val result = runBlocking { OnnxEmbedder(session, dispatcher).embed(intArrayOf(5, 6, 7)) }
        assertEquals(dimension, result.size)
        assertEquals(1f, result[0], 1e-6f)
        assertEquals(1.0, result.sumOf { (it * it).toDouble() }, 1e-6)
    }

    @Test
    fun embedPassesPinnedNamesIdsMaskAndTypes() {
        val session = FakeEncoderSession()
        runBlocking { OnnxEmbedder(session, dispatcher).embed(intArrayOf(5, 6, 7)) }
        val inputs = checkNotNull(session.lastInputs)
        assertEquals(PinnedEncoder.INPUT_NAMES, inputs.keys)
        assertArrayEquals(longArrayOf(5, 6, 7), inputs[PinnedEncoder.INPUT_IDS])
        assertArrayEquals(longArrayOf(1, 1, 1), inputs[PinnedEncoder.ATTENTION_MASK])
        assertArrayEquals(longArrayOf(0, 0, 0), inputs[PinnedEncoder.TOKEN_TYPE_IDS])
        assertEquals(3, session.lastTokenCount)
    }

    @Test
    fun rejectsSessionWithUnexpectedInputNames() {
        val session = FakeEncoderSession(inputNames = setOf("input_ids", "attention_mask"))
        assertThrows(IllegalStateException::class.java) { OnnxEmbedder(session, dispatcher) }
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
                FakeEncoderSession(state = { HiddenState(shape, FloatArray(3 * dimension) { 1f }) })
            val embedder = OnnxEmbedder(session, dispatcher)
            assertThrows(IllegalStateException::class.java) {
                runBlocking { embedder.embed(intArrayOf(1, 2, 3)) }
            }
        }
    }

    @Test
    fun rejectsEmptyTokenIds() {
        val embedder = OnnxEmbedder(FakeEncoderSession(), dispatcher)
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { embedder.embed(IntArray(0)) }
        }
    }

    @Test
    fun embedRunsOnTheGivenDispatcher() {
        val executor = Executors.newSingleThreadExecutor { Thread(it, "embedder-test-thread") }
        try {
            val session = FakeEncoderSession()
            runBlocking {
                OnnxEmbedder(session, executor.asCoroutineDispatcher()).embed(intArrayOf(1, 2))
            }
            assertTrue(checkNotNull(session.lastThreadName).startsWith("embedder-test-thread"))
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun closeClosesTheSession() {
        val session = FakeEncoderSession()
        OnnxEmbedder(session, dispatcher).close()
        assertTrue(session.closed)
    }
}
