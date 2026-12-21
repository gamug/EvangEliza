package io.github.gamug.evangeliza.indexbuilder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreprocessingExperimentReportTest {
    private val ids = (1..HITS_MAX).map { vid(1, 1, it) }

    private fun outcome(query: String, hit: Boolean, line: Int): QueryOutcome {
        val expected = ids.first()
        return QueryOutcome(
            evalQuery(query, expected, line = line),
            listOf(expected),
            if (hit) listOf(expected) else listOf(ids.last())
        )
    }

    /** A version result with [scored] queries of which [hits] hit, the same in every mode. */
    private fun version(name: String, scored: Int, hits: Int): VersionResult {
        val outcomes = (1..scored).map { outcome("consulta secreta $it", it <= hits, it) }
        return VersionResult(name, emptyList(), EvalMode.entries.map { ModeResult(it, outcomes) })
    }

    private fun result(variant: PreprocessingVariant, vararg versions: VersionResult) =
        VariantResult(variant, versions.toList())

    private fun report(vararg results: VariantResult) =
        PreprocessingExperimentReport.format(results.toList(), EvalSettings(), 40)

    @Test
    fun headerSettingsAndRecipeTable() {
        val text = report(result(PreprocessingVariant.V1, version("rv_1858", 4, 2)))
        assertTrue(text.startsWith("# Preprocessing experiments (TASK-091)\n"))
        assertTrue(text.contains("Experimental only: built under index-builder/build/experiments"))
        assertTrue(text.contains("production preprocessing is version 1 (adr-019)."))
        assertTrue(text.contains("rrfK=60, exactRanks=TIED, semanticTopN=15, exactLimit=15."))
        assertTrue(text.contains("Queries: 40."))
        assertTrue(text.contains("| Variant | Passage input | Query input | Scoring |"))
        assertTrue(text.contains("| v1 | passage: + verse text | query: + trimmed query |"))
    }

    @Test
    fun v1RowHasZeroDeltas() {
        val text = report(result(PreprocessingVariant.V1, version("rv_1858", 4, 2)))
        assertTrue(text.contains("| v1 | rv_1858 | 4 | 50.0% | 50.0% | 0.0 pp | 0.0 pp |"))
    }

    @Test
    fun deltasAreSignedAgainstV1OfTheSameVersion() {
        val text =
            report(
                result(
                    PreprocessingVariant.V1,
                    version("rv_1858", 40, 20),
                    version("rv_1909", 40, 20)
                ),
                result(
                    PreprocessingVariant.V1_FLOAT,
                    version("rv_1858", 40, 21),
                    version("rv_1909", 40, 19)
                )
            )
        assertTrue(text.contains("| v1-float | rv_1858 | 40 | 52.5% | 52.5% | +2.5 pp | +2.5 pp |"))
        assertTrue(text.contains("| v1-float | rv_1909 | 40 | 47.5% | 47.5% | -2.5 pp | -2.5 pp |"))
    }

    @Test
    fun withoutV1TheDeltasAreNotAvailable() {
        val text = report(result(PreprocessingVariant.V1_FLOAT, version("rv_1858", 4, 2)))
        assertTrue(text.contains("| v1-float | rv_1858 | 4 | 50.0% | 50.0% | n/a | n/a |"))
    }

    @Test
    fun noScoredQueriesGivesNotAvailable() {
        val text =
            report(
                result(PreprocessingVariant.V1, version("rv_1858", 0, 0)),
                result(PreprocessingVariant.V1_FLOAT, version("rv_1858", 4, 2))
            )
        assertTrue(text.contains("| v1 | rv_1858 | 0 | n/a | n/a | n/a | n/a |"))
        assertTrue(text.contains("| v1-float | rv_1858 | 4 | 50.0% | 50.0% | n/a | n/a |"))
    }

    @Test
    fun anUnscoredVersionOfAVariantIsNotAvailable() {
        val text =
            report(
                result(PreprocessingVariant.V1, version("rv_1858", 4, 2)),
                result(PreprocessingVariant.V1_FLOAT, version("rv_1858", 0, 0))
            )
        assertTrue(text.contains("| v1-float | rv_1858 | 0 | n/a | n/a | n/a | n/a |"))
    }

    @Test
    fun aTinyDifferenceRoundsToZeroWithoutASign() {
        val text =
            report(
                result(PreprocessingVariant.V1, version("rv_1858", 3000, 1500)),
                result(PreprocessingVariant.V1_FLOAT, version("rv_1858", 3000, 1501))
            )
        assertTrue(text.contains("| 0.0 pp | 0.0 pp |"))
        assertFalse(text.contains("-0.0"))
    }

    @Test
    fun noQueryTextAppears() {
        val text = report(result(PreprocessingVariant.V1, version("rv_1858", 4, 2)))
        assertFalse(text.contains("consulta secreta"))
        assertEquals(1, text.lines().count { it.startsWith("| v1 | rv_1858") })
    }

    private companion object {
        const val HITS_MAX = 6
    }
}
