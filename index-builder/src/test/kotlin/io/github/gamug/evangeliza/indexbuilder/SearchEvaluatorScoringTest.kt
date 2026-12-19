package io.github.gamug.evangeliza.indexbuilder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchEvaluatorScoringTest {
    private val ranked = (1..10).map { vid(1, 1, it) }

    private fun semanticHit(expected: Int): Boolean {
        val fake = RecordingCorpus(semantic = ranked)
        val result =
            SearchEvaluator(listOf(evalQuery("q", vid(1, 1, expected))), EvalSettings())
                .evaluate(fake.corpus)
        return result.mode(EvalMode.SEMANTIC).outcomes.single().hit
    }

    @Test
    fun rankOneAndRankFiveAreHits() {
        assertTrue(semanticHit(1))
        assertTrue(semanticHit(5))
    }

    @Test
    fun rankSixIsAMiss() {
        assertFalse(semanticHit(6))
    }

    @Test
    fun anyExpectedIdInTheTopFiveIsAHit() {
        val fake = RecordingCorpus(semantic = ranked)
        val query = evalQuery("q", vid(1, 1, 9), vid(1, 1, 2))
        val result = SearchEvaluator(listOf(query), EvalSettings()).evaluate(fake.corpus)
        assertTrue(result.mode(EvalMode.SEMANTIC).outcomes.single().hit)
    }

    @Test
    fun exactModeTakesTheFirstFiveInBibleOrder() {
        val fake = RecordingCorpus(exact = ranked)
        val result =
            SearchEvaluator(listOf(evalQuery("q", vid(1, 1, 7))), EvalSettings())
                .evaluate(fake.corpus)
        val outcome = result.mode(EvalMode.EXACT).outcomes.single()
        assertEquals(ranked.take(5), outcome.top)
        assertFalse(outcome.hit)
    }

    @Test
    fun aQueryIsScoredOnlyOnTheIdsTheVersionHas() {
        val newTestament = vid(43, 1, 1)
        val available = setOf(newTestament, vid(40, 1, 1))
        val fake = RecordingCorpus(available = available, semantic = listOf(newTestament))
        val mixed = evalQuery("mixed", vid(1, 1, 1), newTestament, line = 3)
        val result = SearchEvaluator(listOf(mixed), EvalSettings()).evaluate(fake.corpus)
        val outcome = result.mode(EvalMode.SEMANTIC).outcomes.single()
        assertEquals(listOf(newTestament), outcome.scoredIds)
        assertTrue(outcome.hit)
    }

    @Test
    fun aQueryWithNoIdLeftIsNotScoredAndNotRetrieved() {
        val fake = RecordingCorpus(semantic = listOf(vid(43, 1, 1)))
        val oldOnly = evalQuery("old", vid(1, 1, 2), line = 18)
        val mixed = evalQuery("mixed", vid(43, 1, 1), line = 19)
        val result = SearchEvaluator(listOf(oldOnly, mixed), EvalSettings()).evaluate(fake.corpus)
        assertEquals(listOf(oldOnly), result.unscored)
        assertEquals(listOf("mixed"), fake.semanticCalls.map { it.first })
        assertEquals(listOf("mixed"), fake.exactCalls.map { it.first })
        EvalMode.entries.forEach { assertEquals(1, result.mode(it).scored) }
    }

    @Test
    fun eachRetrieverIsCalledOnceWithAtLeastFive() {
        val fake = RecordingCorpus(semantic = ranked, exact = ranked)
        val queries = listOf(evalQuery("a", vid(1, 1, 1)), evalQuery("b", vid(1, 1, 2), line = 2))
        SearchEvaluator(queries, EvalSettings()).evaluate(fake.corpus)
        assertEquals(listOf("a" to 15, "b" to 15), fake.semanticCalls)
        assertEquals(listOf("a" to 15, "b" to 15), fake.exactCalls)
        val small = RecordingCorpus(semantic = ranked, exact = ranked)
        SearchEvaluator(queries.take(1), EvalSettings(semanticTopN = 2, exactLimit = 3))
            .evaluate(small.corpus)
        assertEquals(listOf("a" to 5), small.semanticCalls)
        assertEquals(listOf("a" to 5), small.exactCalls)
    }

    @Test
    fun modeResultCountsHitsAndMisses() {
        val fake = RecordingCorpus(semantic = ranked)
        val queries =
            listOf(
                evalQuery("a", vid(1, 1, 1), line = 1),
                evalQuery("b", vid(1, 1, 8), line = 2),
                evalQuery("c", vid(1, 1, 3), line = 3)
            )
        val result = SearchEvaluator(queries, EvalSettings()).evaluate(fake.corpus)
        val semantic = result.mode(EvalMode.SEMANTIC)
        assertEquals(3, semantic.scored)
        assertEquals(2, semantic.hits)
        assertEquals(listOf(2), semantic.misses.map { it.query.line })
        assertFalse(semantic.passed)
        assertEquals(EvalMode.entries, result.modes.map { it.mode })
        assertEquals("rvg_2004", result.version)
    }

    @Test
    fun allPassedNeedsEveryVersionToPassTheMode() {
        val good =
            VersionResult(
                "rvg_2004",
                emptyList(),
                EvalMode.entries.map { ModeResult(it, emptyList()) }
            )
        val missed = QueryOutcome(evalQuery("q", vid(1, 1, 1)), listOf(vid(1, 1, 1)), emptyList())
        val bad =
            VersionResult(
                "rv_1909",
                emptyList(),
                listOf(
                    ModeResult(EvalMode.HYBRID, listOf(missed)),
                    ModeResult(EvalMode.SEMANTIC, emptyList()),
                    ModeResult(EvalMode.EXACT, emptyList())
                )
            )
        assertTrue(allPassed(listOf(good), HEADLINE_MODE))
        assertFalse(allPassed(listOf(good, bad), HEADLINE_MODE))
        assertTrue(allPassed(listOf(good, bad), EvalMode.EXACT))
        assertEquals(EvalMode.HYBRID, HEADLINE_MODE)
    }
}
