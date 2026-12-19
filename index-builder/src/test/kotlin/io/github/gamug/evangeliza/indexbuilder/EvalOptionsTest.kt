package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.ranking.ExactRanks
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class EvalOptionsTest {
    private val valid =
        linkedMapOf(
            "--queries" to "q.tsv",
            "--bible-dir" to "b",
            "--model-dir" to "m",
            "--index-dir" to "i",
            "--versions" to "rvg_2004,rv_1858",
            "--report-file" to "out/r.md",
            "--rrf-k" to "30",
            "--exact-ranks" to "IN_ORDER",
            "--semantic-top-n" to "12",
            "--exact-limit" to "9",
            "--fail-on-miss" to "true"
        )

    private fun args(changes: Map<String, String> = emptyMap()) =
        (valid + changes).flatMap { listOf(it.key, it.value) }

    private fun assertRejected(args: List<String>) {
        assertThrows(IllegalArgumentException::class.java) { EvalOptions.parse(args) }
    }

    @Test
    fun parsesEveryOption() {
        val options = EvalOptions.parse(args())
        assertEquals(File("q.tsv"), options.paths.queriesFile)
        assertEquals(File("b"), options.paths.bibleDir)
        assertEquals(File("m"), options.paths.modelDir)
        assertEquals(File("i"), options.paths.indexDir)
        assertEquals(File("out/r.md"), options.paths.reportFile)
        assertEquals(listOf("rvg_2004", "rv_1858"), options.versions)
        assertEquals(EvalSettings(30, ExactRanks.IN_ORDER, 12, 9), options.settings)
        assertEquals(true, options.failOnMiss)
    }

    @Test
    fun falseIsAccepted() {
        assertFalse(EvalOptions.parse(args(mapOf("--fail-on-miss" to "false"))).failOnMiss)
    }

    @Test
    fun rejectsAnUnknownOption() = assertRejected(args() + listOf("--threads", "4"))

    @Test
    fun rejectsARepeatedOption() = assertRejected(args() + listOf("--rrf-k", "10"))

    @Test
    fun rejectsAMissingOption() = assertRejected(args().dropLast(2))

    @Test
    fun rejectsAnOptionWithoutValue() = assertRejected(args().dropLast(1))

    @Test
    fun rejectsBadVersions() {
        assertRejected(args(mapOf("--versions" to "kjv")))
        assertRejected(args(mapOf("--versions" to "rvg_2004,rvg_2004")))
    }

    @Test
    fun rejectsBadNumbers() {
        assertRejected(args(mapOf("--rrf-k" to "0")))
        assertRejected(args(mapOf("--rrf-k" to "x")))
        assertRejected(args(mapOf("--semantic-top-n" to "0")))
        assertRejected(args(mapOf("--exact-limit" to "0")))
    }

    @Test
    fun rejectsBadRanksAndFlag() {
        assertRejected(args(mapOf("--exact-ranks" to "FOO")))
        assertRejected(args(mapOf("--fail-on-miss" to "yes")))
    }

    @Test
    fun settingsDefaultsAreTheAppValues() {
        val settings = EvalSettings()
        assertEquals(60, settings.rrfK)
        assertEquals(ExactRanks.TIED, settings.exactRanks)
        assertEquals(15, settings.semanticTopN)
        assertEquals(15, settings.exactLimit)
    }

    @Test
    fun settingsRejectValuesBelowOne() {
        assertThrows(IllegalArgumentException::class.java) { EvalSettings(rrfK = 0) }
        assertThrows(IllegalArgumentException::class.java) { EvalSettings(semanticTopN = 0) }
        assertThrows(IllegalArgumentException::class.java) { EvalSettings(exactLimit = 0) }
    }
}
