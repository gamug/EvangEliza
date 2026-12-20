package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.ranking.ExactRanks
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ExperimentOptionsTest {
    private val valid =
        linkedMapOf(
            "--queries" to "q.tsv",
            "--bible-dir" to "b",
            "--model-dir" to "m",
            "--cache-dir" to "c",
            "--report-dir" to "r",
            "--versions" to "rv_1858,rv_1909",
            "--variants" to "v1,context-1",
            "--rrf-k" to "30",
            "--exact-ranks" to "IN_ORDER",
            "--semantic-top-n" to "12",
            "--exact-limit" to "9"
        )

    private fun args(changes: Map<String, String> = emptyMap()) =
        (valid + changes).flatMap { listOf(it.key, it.value) }

    private fun assertRejected(args: List<String>) {
        assertThrows(IllegalArgumentException::class.java) { ExperimentOptions.parse(args) }
    }

    @Test
    fun parsesEveryOption() {
        val options = ExperimentOptions.parse(args())
        assertEquals(File("q.tsv"), options.paths.queriesFile)
        assertEquals(File("b"), options.paths.bibleDir)
        assertEquals(File("m"), options.paths.modelDir)
        assertEquals(File("c"), options.paths.cacheDir)
        assertEquals(File("r"), options.paths.reportDir)
        assertEquals(listOf("rv_1858", "rv_1909"), options.versions)
        assertEquals(
            listOf(PreprocessingVariant.V1, PreprocessingVariant.CONTEXT_ONE),
            options.variants
        )
        assertEquals(EvalSettings(30, ExactRanks.IN_ORDER, 12, 9), options.settings)
    }

    @Test
    fun rejectsAnOddArgumentCount() {
        assertRejected(args() + "--rrf-k")
    }

    @Test
    fun rejectsAnUnknownOption() {
        assertRejected(args() + listOf("--other", "x"))
    }

    @Test
    fun rejectsARepeatedOption() {
        assertRejected(args() + listOf("--rrf-k", "5"))
    }

    @Test
    fun rejectsAMissingOption() {
        for (name in valid.keys) {
            assertRejected(args().chunked(2).filter { it[0] != name }.flatten())
        }
    }

    @Test
    fun rejectsBadVersions() {
        assertRejected(args(mapOf("--versions" to "rv_1858,nope")))
        assertRejected(args(mapOf("--versions" to "rv_1858,rv_1858")))
    }

    @Test
    fun rejectsBadVariants() {
        assertRejected(args(mapOf("--variants" to "v1,nope")))
        assertRejected(args(mapOf("--variants" to "v1,v1")))
    }

    @Test
    fun rejectsBadNumbersAndRanks() {
        assertRejected(args(mapOf("--rrf-k" to "0")))
        assertRejected(args(mapOf("--semantic-top-n" to "x")))
        assertRejected(args(mapOf("--exact-limit" to "-1")))
        assertRejected(args(mapOf("--exact-ranks" to "tied")))
    }
}
