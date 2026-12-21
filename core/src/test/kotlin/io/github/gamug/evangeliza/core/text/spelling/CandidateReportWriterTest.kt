package io.github.gamug.evangeliza.core.text.spelling

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class CandidateReportWriterTest {
    private val candidates =
        listOf(
            Candidate(
                "fazer",
                Confidence.A,
                "hacer",
                "F_H+C_Z",
                listOf("aa", "bb"),
                VariantStat(2, 1),
                VariantStat(1, 0),
                ModernCounts(0, 3, 9)
            ),
            Candidate(
                "casz",
                Confidence.B,
                "casa",
                "EDIT1",
                emptyList(),
                VariantStat(1, 0),
                VariantStat(0, 0),
                ModernCounts(1, 1, 2)
            ),
            Candidate(
                "moyses",
                Confidence.C,
                null,
                null,
                emptyList(),
                VariantStat(0, 0),
                VariantStat(2, 2),
                null
            )
        )

    private fun text(write: (Appendable) -> Unit): String = StringBuilder().also(write).toString()

    @Test
    fun reviewHasTheExactHeaderAndRows() {
        val review = text { CandidateReportWriter.writeReview(candidates, it) }

        val header =
            "decision\tvariant\tmodern\tclass\trule\tcount_1858\tcount_1909\tmodern_count_1858\t" +
                "modern_count_1909\tmodern_count_rvg2004\tcap_pct\talternatives"
        assertEquals(
            listOf(
                header,
                "\tfazer\thacer\tA\tF_H+C_Z\t2\t1\t0\t3\t9\t33\taa,bb",
                "\tcasz\tcasa\tB\tEDIT1\t1\t0\t1\t1\t2\t0\t",
                "\tmoyses\t\tC\t\t0\t2\t\t\t\t100\t"
            ),
            review.trimEnd('\n').split('\n')
        )
        assertFalse('\r' in review)
        assertEquals('\n', review.last())
    }

    @Test
    fun summaryCountsPerVersionClassAndRule() {
        val summary = text { CandidateReportWriter.writeSummary(candidates, it) }

        assertEquals(
            "# Old-spelling candidates\n\n## Candidates per version\n\n" +
                "- rv_1858: 2\n- rv_1909: 2\n- both: 3\n\n" +
                "## Candidates per class\n\n- A: 1\n- B: 1\n- C: 1\n\n## Candidates per rule\n\n" +
                "- EDIT1: 1\n- F_H+C_Z: 1\n",
            summary
        )
    }

    @Test
    fun joinsHaveAHeaderAndOneRowPerForm() {
        val joins =
            text {
                CandidateReportWriter.writeJoins(
                    listOf(JoinedForm("hac-er", 1, 2, "hacer", true)),
                    it
                )
            }

        assertEquals(
            "joined_form\tcount_1858\tcount_1909\tconcatenated\tconcatenated_in_rvg2004\nhac-er\t1\t2\thacer\ttrue\n",
            joins
        )
    }
}
