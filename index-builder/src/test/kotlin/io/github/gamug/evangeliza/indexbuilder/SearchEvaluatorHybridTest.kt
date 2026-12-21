package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.ranking.ExactRanks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchEvaluatorHybridTest {
    private fun hybridTop(fake: RecordingCorpus, settings: EvalSettings) =
        SearchEvaluator(listOf(evalQuery("q", fake.corpus.available.first())), settings)
            .evaluate(fake.corpus)
            .mode(EvalMode.HYBRID)
            .outcomes
            .single()
            .top

    @Test
    fun aVerseInBothListsBeatsTheSemanticFirst() {
        val first = vid(1, 1, 1)
        val both = vid(1, 1, 2)
        val fake = RecordingCorpus(semantic = listOf(first, both), exact = listOf(both))
        val top = hybridTop(fake, EvalSettings())
        assertEquals(listOf(both, first), top)
    }

    @Test
    fun theConstantKChangesTheFusedOrder() {
        val exact = (1..20).map { vid(2, 1, it) }
        val early = vid(2, 1, 20)
        val late = vid(2, 1, 5)
        val semantic = listOf(early, vid(3, 1, 1), vid(3, 1, 2), vid(3, 1, 3), late)
        val fake = RecordingCorpus(semantic = semantic, exact = exact)
        val settings = EvalSettings(exactRanks = ExactRanks.IN_ORDER, exactLimit = 20)
        assertEquals(early, hybridTop(fake, settings.copy(rrfK = 1)).first())
        assertEquals(late, hybridTop(fake, settings.copy(rrfK = 60)).first())
    }

    @Test
    fun inOrderRanksTheExactListByPosition() {
        val semantic = vid(5, 1, 1)
        val exact = listOf(vid(1, 1, 1), vid(1, 1, 2), vid(1, 1, 3))
        val fake = RecordingCorpus(semantic = listOf(semantic), exact = exact)
        val tied = hybridTop(fake, EvalSettings(exactRanks = ExactRanks.TIED))
        val inOrder = hybridTop(fake, EvalSettings(exactRanks = ExactRanks.IN_ORDER))
        assertEquals(exact + semantic, tied)
        assertEquals(listOf(exact[0], semantic, exact[1], exact[2]), inOrder)
    }

    @Test
    fun semanticTopNKeepsTheLowerRanksOutOfTheFusion() {
        val semantic = listOf(vid(1, 1, 1), vid(1, 1, 2), vid(1, 1, 3))
        val fake = RecordingCorpus(semantic = semantic)
        val query = evalQuery("q", vid(1, 1, 3))
        val result =
            SearchEvaluator(listOf(query), EvalSettings(semanticTopN = 2)).evaluate(fake.corpus)
        assertEquals(semantic.take(2), result.mode(EvalMode.HYBRID).outcomes.single().top)
        assertFalse(result.mode(EvalMode.HYBRID).outcomes.single().hit)
        assertTrue(result.mode(EvalMode.SEMANTIC).outcomes.single().hit)
    }

    @Test
    fun exactLimitKeepsTheLaterMatchesOutOfTheFusion() {
        val exact = (1..8).map { vid(1, 1, it) }
        val fake = RecordingCorpus(exact = exact)
        val top = hybridTop(fake, EvalSettings(exactLimit = 2))
        assertEquals(exact.take(2), top)
    }
}
