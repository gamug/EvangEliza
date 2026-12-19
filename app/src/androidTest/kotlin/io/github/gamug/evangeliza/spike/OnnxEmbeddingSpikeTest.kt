package io.github.gamug.evangeliza.spike

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.system.Os
import android.system.OsConstants
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.gamug.evangeliza.data.embedding.OrtEnvironments
import java.io.File
import java.nio.LongBuffer
import kotlin.math.abs
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * RSK-014 spike: loads the quantized multilingual-e5-small model with onnxruntime-android on a
 * 16 KB page size device and embeds one fixed sentence. The model is pushed by hand; see
 * docs/ENVIRONMENT.md, section "Instrumented tests and the 16 KB check". WI-009 replaces the
 * hard-coded token ids with the Kotlin tokenizer.
 */
@RunWith(AndroidJUnit4::class)
class OnnxEmbeddingSpikeTest {
    @Test
    fun embedsOneFixedSentenceWithTheModelDimension() {
        val model = File(MODEL_PATH)
        assertTrue(
            "Model not found or not readable at $MODEL_PATH. Push it as described in " +
                "docs/ENVIRONMENT.md, section \"$ENVIRONMENT_SECTION\".",
            model.isFile && model.canRead()
        )
        assertEquals("Model size of $MODEL_PATH", MODEL_BYTES, model.length())

        val embedding = embed(model)

        val norm = sqrt(embedding.sumOf { (it * it).toDouble() }).toFloat()
        val head = embedding.take(HEAD_SIZE)
        val pageSize = Os.sysconf(OsConstants._SC_PAGESIZE)
        Log.i(
            TAG,
            "pageSize=$pageSize dimension=${embedding.size} norm=$norm first$HEAD_SIZE=$head"
        )

        assertEquals("Embedding dimension", DIMENSION, embedding.size)
        assertTrue("All values must be finite", embedding.all { it.isFinite() })
        assertEquals("L2 norm", 1f, norm, NORM_TOLERANCE)
        val cosine = cosineWithReference(embedding)
        Log.i(TAG, "cosineWithReference=$cosine")
        assertTrue("Cosine with the Python reference is $cosine", cosine >= COSINE_MINIMUM)
    }

    private fun embed(model: File): List<Float> = OrtEnvironments.shared().use { env ->
        env.createSession(model.absolutePath, OrtSession.SessionOptions()).use { session ->
            assertEquals("Model input names", INPUT_NAMES.toSet(), session.inputNames)
            runSession(env, session)
        }
    }

    private fun runSession(env: OrtEnvironment, session: OrtSession): List<Float> {
        val tensors = buildInputs(env)
        try {
            session.run(tensors).use { result ->
                val output = result.get(OUTPUT_NAME).get() as OnnxTensor
                assertEquals(
                    "Output shape",
                    listOf(1L, TOKEN_IDS.size.toLong(), DIMENSION.toLong()),
                    output.info.shape.toList()
                )
                return normalize(meanPool(output))
            }
        } finally {
            tensors.values.forEach { it.close() }
        }
    }

    private fun buildInputs(env: OrtEnvironment): Map<String, OnnxTensor> {
        val shape = longArrayOf(1L, TOKEN_IDS.size.toLong())
        val ids = TOKEN_IDS.map { it.toLong() }.toLongArray()
        val mask = LongArray(ids.size) { 1L }
        val types = LongArray(ids.size)
        val tensors = LinkedHashMap<String, OnnxTensor>()
        try {
            tensors[INPUT_NAMES[0]] = OnnxTensor.createTensor(env, LongBuffer.wrap(ids), shape)
            tensors[INPUT_NAMES[1]] = OnnxTensor.createTensor(env, LongBuffer.wrap(mask), shape)
            tensors[INPUT_NAMES[2]] = OnnxTensor.createTensor(env, LongBuffer.wrap(types), shape)
        } catch (e: RuntimeException) {
            tensors.values.forEach { it.close() }
            throw e
        }
        return tensors
    }

    /** Mean of the token vectors; the attention mask is all ones, so every token counts. */
    private fun meanPool(output: OnnxTensor): FloatArray {
        val hidden = FloatArray(TOKEN_IDS.size * DIMENSION)
        output.floatBuffer.get(hidden)
        val pooled = FloatArray(DIMENSION)
        for (token in TOKEN_IDS.indices) {
            for (axis in 0 until DIMENSION) {
                pooled[axis] += hidden[token * DIMENSION + axis]
            }
        }
        return FloatArray(DIMENSION) { pooled[it] / TOKEN_IDS.size }
    }

    private fun cosineWithReference(embedding: List<Float>): Double {
        val stream = checkNotNull(javaClass.classLoader?.getResourceAsStream(REFERENCE_RESOURCE)) {
            "Missing resource $REFERENCE_RESOURCE"
        }
        val reference = stream.bufferedReader().use { reader ->
            reader.readLines().filter { it.isNotBlank() }.map { it.trim().toFloat() }
        }
        assertEquals("Reference dimension", DIMENSION, reference.size)
        return embedding.indices.sumOf { (embedding[it] * reference[it]).toDouble() }
    }

    private fun normalize(vector: FloatArray): List<Float> {
        val length = sqrt(vector.sumOf { (it * it).toDouble() }).toFloat()
        return vector.map { it / length }
    }

    private companion object {
        const val TAG = "Rsk014Spike"
        const val MODEL_PATH =
            "/data/local/tmp/evangeliza-models/intfloat-multilingual-e5-small_quantized.onnx"
        const val ENVIRONMENT_SECTION = "Instrumented tests and the 16 KB check"
        const val MODEL_BYTES = 118_322_512L
        const val DIMENSION = 384
        const val HEAD_SIZE = 4
        const val NORM_TOLERANCE = 1e-4f
        const val COSINE_MINIMUM = 0.99
        const val REFERENCE_RESOURCE = "rsk014/reference-embedding.txt"
        const val OUTPUT_NAME = "last_hidden_state"
        val INPUT_NAMES = listOf("input_ids", "attention_mask", "token_type_ids")

        // 'query: En el principio creó Dios los cielos y la tierra'
        val TOKEN_IDS = listOf(
            0, 41, 1294, 12, 357, 88, 37004, 7359, 849, 39574, 388, 89871, 7, 113, 21, 75371, 2
        )
    }
}
