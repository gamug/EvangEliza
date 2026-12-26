package io.github.gamug.evangeliza.data.embedding

import io.github.gamug.evangeliza.core.embedding.PinnedEncoder
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class OnnxEmbedderTest {
    private val dispatcher = Dispatchers.Unconfined

    @Test
    fun embedReturnsUnitVectorOfPinnedDimension() {
        val result =
            runBlocking {
                OnnxEmbedder(FakeEncoderSession(), dispatcher).embed(intArrayOf(5, 6, 7))
            }
        assertEquals(PinnedEncoder.DIMENSION, result.size)
        assertEquals(1.0, result.sumOf { (it * it).toDouble() }, 1e-6)
    }

    @Test
    fun rejectsSessionWithUnexpectedInputNames() {
        val session =
            FakeEncoderSession(inputNames = setOf("input_ids", "attention_mask", "token_type_ids"))
        assertThrows(IllegalStateException::class.java) { OnnxEmbedder(session, dispatcher) }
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
