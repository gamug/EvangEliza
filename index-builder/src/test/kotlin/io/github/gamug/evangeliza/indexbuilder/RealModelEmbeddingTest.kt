package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.embedding.PinnedEncoder
import io.github.gamug.evangeliza.core.embedding.SequenceEmbedder
import io.github.gamug.evangeliza.core.hash.Sha256
import io.github.gamug.evangeliza.core.index.PinnedIndexIdentity
import io.github.gamug.evangeliza.core.tokenizer.E5TokenizerLoader
import io.github.gamug.evangeliza.core.tokenizer.passageInput
import io.github.gamug.evangeliza.core.tokenizer.queryInput
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val QUERY = "cómo cuidar a un perro enfermo"
private const val RELATED = "El veterinario explicó qué hacer cuando la mascota tiene fiebre."
private const val UNRELATED = "La estación de tren abre a las seis de la mañana."
private const val DIMENSION = 768
private const val UNIT_TOLERANCE = 1e-5

/**
 * Local only (`:index-builder:realModelEmbedding`), never part of CI or the gate: it needs the real model (adr-020).
 * Embeds three invented sentences and checks the input names, the size, finiteness and unit length of the vectors.
 */
class RealModelEmbeddingTest {
    private val modelDir = File(requireNotNull(System.getProperty("evangeliza.modelDir")))

    private fun dot(a: FloatArray, b: FloatArray): Double =
        a.indices.sumOf { (a[it] * b[it]).toDouble() }

    @Test
    fun embedsInventedSentencesWithTheBaseModel() {
        val modelFile = File(modelDir, MODEL_FILE_NAME)
        check(modelFile.isFile) { "MISSING: ${modelFile.path}" }
        assertEquals(PinnedIndexIdentity.MODEL_SHA256, Sha256.hex(Sha256.ofFile(modelFile)))
        val tokenizer = E5TokenizerLoader.fromModelDir(modelDir)
        val vectors =
            OrtJvmEncoderSession.open(modelFile).use { session ->
                assertEquals(PinnedEncoder.INPUT_NAMES, session.inputNames)
                val embedder = SequenceEmbedder(session)
                listOf(queryInput(QUERY), passageInput(RELATED), passageInput(UNRELATED))
                    .map { embedder.embed(tokenizer.encode(it)) }
            }
        for (vector in vectors) {
            assertEquals(DIMENSION, vector.size)
            assertTrue("a value is not finite", vector.all { it.isFinite() })
            assertEquals(1.0, vector.sumOf { (it * it).toDouble() }, UNIT_TOLERANCE)
        }
        val near = dot(vectors[0], vectors[1])
        val far = dot(vectors[0], vectors[2])
        println("real-model embedding: dimension $DIMENSION, cos related $near, cos unrelated $far")
        assertTrue("related $near is not above unrelated $far", near > far)
    }
}
