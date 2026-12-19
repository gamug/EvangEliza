package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.ranking.ExactRanks
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchEvalReportTest {
    private val hit = vid(43, 11, 35)
    private val other = vid(43, 11, 33)

    private fun outcome(line: Int, query: String, top: List<VerseId>) =
        QueryOutcome(evalQuery(query, hit, line = line), listOf(hit), top)

    private val full =
        VersionResult(
            "rvg_2004",
            emptyList(),
            listOf(
                ModeResult(
                    EvalMode.HYBRID,
                    listOf(
                        outcome(1, "luz clara", listOf(hit)),
                        outcome(2, "agua viva", listOf(hit, other)),
                        outcome(12, "pan del cielo", listOf(other, vid(43, 11, 34)))
                    )
                ),
                ModeResult(EvalMode.SEMANTIC, listOf(outcome(1, "luz clara", listOf(hit)))),
                ModeResult(EvalMode.EXACT, listOf(outcome(5, "sin salida", emptyList())))
            )
        )

    private val partial =
        VersionResult(
            "rv_1858",
            listOf(
                evalQuery("antiguo", vid(1, 1, 1), line = 18),
                evalQuery("viejo", vid(1, 1, 2), line = 25)
            ),
            EvalMode.entries.map { ModeResult(it, emptyList()) }
        )

    private val settings = EvalSettings(60, ExactRanks.TIED, 15, 15)
    private val report = SearchEvalReport.format(listOf(full, partial), settings, 40)

    @Test
    fun headerAndSettingsLines() {
        assertTrue(report.startsWith("# Search evaluation (AC-FR013-02)\n"))
        assertTrue(report.contains("Top 5, pass threshold 100%. Headline mode: hybrid.\n"))
        assertTrue(
            report.contains(
                "Settings: rrfK=60, exactRanks=TIED, semanticTopN=15, exactLimit=15. Queries: 40.\n"
            )
        )
    }

    @Test
    fun tableHasARowPerVersionAndMode() {
        assertTrue(report.contains("| Version | Mode | Scored | Hits | Hit rate |\n"))
        assertTrue(report.contains("| rvg_2004 | hybrid | 3 | 2 | 66.7% |\n"))
        assertTrue(report.contains("| rvg_2004 | semantic | 1 | 1 | 100.0% |\n"))
        assertTrue(report.contains("| rvg_2004 | exact | 1 | 0 | 0.0% |\n"))
        assertTrue(report.contains("| rv_1858 | hybrid | 0 | 0 | n/a |\n"))
    }

    @Test
    fun missLinesShowLineQueryExpectedAndTopIds() {
        assertTrue(report.contains("Misses (hybrid):\n"))
        assertTrue(
            report.contains(
                "- line 12 | pan del cielo | expected 43-11-35 | top 5: 43-11-33, 43-11-34\n"
            )
        )
        assertTrue(report.contains("- line 5 | sin salida | expected 43-11-35 | top 5: (none)\n"))
        assertTrue(report.contains("Misses (semantic):\n- none\n"))
    }

    @Test
    fun unscoredQueriesAreCountedWithTheirLines() {
        assertTrue(report.contains("## rvg_2004\n"))
        assertTrue(
            report.contains("Not scored (no expected id in this version): 0\n")
        )
        assertTrue(
            report.contains("Not scored (no expected id in this version): 2 (lines 18, 25)\n")
        )
    }

    @Test
    fun verdictMarksOnlyTheHybridLineAsTheAcceptanceCriterion() {
        assertTrue(report.contains("## Verdict\n"))
        assertTrue(report.contains("- hybrid (AC-FR013-02): FAIL (rvg_2004 66.7%, rv_1858 n/a)\n"))
        assertTrue(
            report.contains("- semantic (informational): PASS (rvg_2004 100.0%, rv_1858 n/a)\n")
        )
        assertTrue(report.contains("- exact (informational): FAIL (rvg_2004 0.0%, rv_1858 n/a)\n"))
        assertFalse(report.contains("semantic (AC-FR013-02)"))
    }

    @Test
    fun aPassingRunSaysPass() {
        val passing = SearchEvalReport.format(listOf(partial), settings, 40)
        assertTrue(passing.contains("- hybrid (AC-FR013-02): PASS (rv_1858 n/a)\n"))
    }

    @Test
    fun noVerseTextAppears() {
        assertFalse(report.contains("SENTINEL"))
    }
}
