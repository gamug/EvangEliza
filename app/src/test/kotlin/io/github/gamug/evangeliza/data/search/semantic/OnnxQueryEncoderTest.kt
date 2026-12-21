package io.github.gamug.evangeliza.data.search.semantic

import io.github.gamug.evangeliza.data.embedding.FakeEncoderSession
import io.github.gamug.evangeliza.data.embedding.OnnxEmbedder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OnnxQueryEncoderTest {
    private val session = FakeEncoderSession()
    private val seen = mutableListOf<String>()
    private val encoder = OnnxQueryEncoder(
        tokenize = {
            seen.add(it)
            intArrayOf(0, 5, 2)
        },
        embedder = OnnxEmbedder(session, Dispatchers.Unconfined),
        dispatcher = Dispatchers.Unconfined
    )

    @Test
    fun addsTheQueryPrefixToTheTrimmedTextAndNothingElse() {
        runBlocking { encoder.encode("  Invented Words  ") }

        assertEquals(listOf("query: Invented Words"), seen)
    }

    @Test
    fun returnsAUnitVector() {
        val vector = runBlocking { encoder.encode("x") }

        assertEquals(1.0, vector.sumOf { (it * it).toDouble() }, 1e-4)
        assertEquals(3, session.lastTokenCount)
    }

    @Test
    fun closingClosesTheSession() {
        encoder.close()

        assertTrue(session.closed)
    }
}
