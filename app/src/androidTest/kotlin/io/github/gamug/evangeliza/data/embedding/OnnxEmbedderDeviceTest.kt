package io.github.gamug.evangeliza.data.embedding

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.gamug.evangeliza.core.embedding.PinnedEncoder
import java.io.File
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Checks [OnnxEmbedder] with the real model on a device against the RSK-014 Python reference. The model is
 * pushed by hand; see docs/ENVIRONMENT.md, section "Search latency benchmark (RSK-001)". The argument
 * `modelDir` overrides the folder.
 */
@RunWith(AndroidJUnit4::class)
class OnnxEmbedderDeviceTest {
    @Test
    fun embedsTheRsk014ReferenceWithCosineAtLeast099() {
        val dir = InstrumentationRegistry.getArguments().getString("modelDir") ?: DEFAULT_MODEL_DIR
        val model = File(dir, MODEL_FILE)
        val embedding =
            runBlocking {
                loadOnnxEmbedder(model, Dispatchers.Default).use { it.embed(TOKEN_IDS) }
            }
        val norm = sqrt(embedding.sumOf { (it * it).toDouble() })
        val cosine = cosineWithReference(embedding)
        Log.i(TAG, "dimension=${embedding.size} norm=$norm cosineWithReference=$cosine")
        assertEquals("Embedding dimension", PinnedEncoder.DIMENSION, embedding.size)
        assertEquals("L2 norm", 1.0, norm, NORM_TOLERANCE)
        assertTrue("Cosine with the Python reference is $cosine", cosine >= COSINE_MINIMUM)
    }

    private fun cosineWithReference(embedding: FloatArray): Double {
        val stream = checkNotNull(javaClass.classLoader?.getResourceAsStream(REFERENCE_RESOURCE)) {
            "Missing resource $REFERENCE_RESOURCE"
        }
        val reference =
            stream.bufferedReader().use { reader ->
                reader.readLines().filter { it.isNotBlank() }.map { it.trim().toFloat() }
            }
        assertEquals("Reference dimension", embedding.size, reference.size)
        return embedding.indices.sumOf { (embedding[it] * reference[it]).toDouble() }
    }

    private companion object {
        const val TAG = "Rsk001Spike"
        const val DEFAULT_MODEL_DIR = "/data/local/tmp/evangeliza-models"
        const val MODEL_FILE = "intfloat-multilingual-e5-small_quantized.onnx"
        const val NORM_TOLERANCE = 1e-4
        const val COSINE_MINIMUM = 0.99
        const val REFERENCE_RESOURCE = "rsk014/reference-embedding.txt"

        // The 17 token ids of the RSK-014 sentence (docs/spikes/rsk-014-onnx-16kb.md); numbers only.
        val TOKEN_IDS =
            intArrayOf(
                0, 41, 1294, 12, 357, 88, 37004, 7359, 849, 39574, 388, 89871, 7, 113, 21, 75371, 2
            )
    }
}
