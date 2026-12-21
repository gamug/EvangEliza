package io.github.gamug.evangeliza.core.text.spelling

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CandidateFinderTest {
    private val vocabularies =
        mapOf(
            RVG_2004 to vocabularyOf("hacer hacer vida casa casa"),
            RV_1858 to vocabularyOf("Fazer fazer Moyses casz 123 qqqqqq"),
            RV_1909 to vocabularyOf("fazer vida bida Moyses")
        )

    private val candidates = CandidateFinder().find(vocabularies)

    @Test
    fun sortsByClassThenCountThenForm() {
        assertEquals(
            listOf("fazer", "bida", "casz", "moyses", "qqqqqq"),
            candidates.map {
                it.variant
            }
        )
        assertEquals(
            listOf(Confidence.A, Confidence.A, Confidence.B, Confidence.C, Confidence.C),
            candidates.map { it.confidence }
        )
    }

    @Test
    fun skipsModernFormsAndNumbers() {
        assertTrue(candidates.none { it.variant in setOf("vida", "hacer", "123") })
    }

    @Test
    fun fillsTheProposalAndTheCounts() {
        val fazer = candidates.first()

        assertEquals("hacer", fazer.modern)
        assertEquals("C_Z+F_H", fazer.rule)
        assertEquals(VariantStat(2, 1), fazer.rv1858)
        assertEquals(VariantStat(1, 0), fazer.rv1909)
        assertEquals(ModernCounts(0, 0, 2), fazer.modernCounts)
        assertEquals(33, fazer.capitalizedPercent)
    }

    @Test
    fun marksProperNamesWithTheirCapitalShare() {
        val moyses = candidates.first { it.variant == "moyses" }

        assertEquals(Confidence.C, moyses.confidence)
        assertEquals(null, moyses.modernCounts)
        assertEquals(100, moyses.capitalizedPercent)
    }

    @Test
    fun usesTheNearestWordWhenNoRuleMatches() {
        val casz = candidates.first { it.variant == "casz" }

        assertEquals("casa", casz.modern)
        assertEquals("EDIT1", casz.rule)
    }

    @Test
    fun listsJoinedFormsWithTheirConcatenation() {
        val joinable =
            mapOf(
                RVG_2004 to vocabularyOf("hacer"),
                RV_1858 to vocabularyOf("hac-er"),
                RV_1909 to vocabularyOf("xo-ya")
            )
        val joins = CandidateFinder().joinedForms(joinable)

        assertEquals(
            listOf(
                JoinedForm("hac-er", 1, 0, "hacer", true),
                JoinedForm("xo-ya", 0, 1, "xoya", false)
            ),
            joins
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun aMissingVocabularyFails() {
        CandidateFinder().find(mapOf(RVG_2004 to vocabularyOf("a")))
    }
}
