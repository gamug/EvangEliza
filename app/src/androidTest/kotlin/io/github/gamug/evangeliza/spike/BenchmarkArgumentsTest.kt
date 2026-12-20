package io.github.gamug.evangeliza.spike

import android.os.Bundle
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

/** Checks the instrumentation arguments of the benchmarks. Needs no model. */
@RunWith(AndroidJUnit4::class)
class BenchmarkArgumentsTest {
    private fun bundle(vararg pairs: Pair<String, String>) = Bundle().apply {
        pairs.forEach { (key, value) -> putString(key, value) }
    }

    @Test
    fun defaultsAreTheSmallModel() {
        val args = BenchmarkArguments(bundle())
        assertEquals(ModelProfile.SMALL, args.model)
        assertEquals(ModelProfile.SMALL.defaultDir, args.modelDir)
        assertEquals(args.modelDir, args.tokenizerDir)
        assertEquals(0, args.sustained)
        assertFalse(RerankArguments(bundle()).enabled)
    }

    @Test
    fun baseModelUsesItsFolderAndTheSmallTokenizer() {
        val args = BenchmarkArguments(bundle("model" to "base"))
        assertEquals(ModelProfile.BASE.defaultDir, args.modelDir)
        assertEquals(768, args.model.dimension)
        assertEquals(ModelProfile.SMALL.defaultDir, args.tokenizerDir)
    }

    @Test
    fun badValuesAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            BenchmarkArguments(bundle("model" to "large"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            BenchmarkArguments(bundle("sustained" to "60"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            BenchmarkArguments(bundle("sustainedRerank" to "50"))
        }
    }

    @Test
    fun rerankCandidatesAreParsed() {
        val args = RerankArguments(bundle("candidates" to "20, 50"))
        assertEquals(listOf(20, 50), args.candidates)
        assertEquals(0, args.rerankBatch)
    }
}
