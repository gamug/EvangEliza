package io.github.gamug.evangeliza.core.ranking

import io.github.gamug.evangeliza.core.bible.VerseId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

private const val BIG_LIMIT = 100

private fun v(verse: Int) = VerseId(1, 1, verse)

class ReciprocalRankFusionMergeTest {
    private val a = v(1)
    private val b = v(2)
    private val c = v(3)
    private val d = v(4)

    @Test
    fun aVerseFoundByTwoQueriesRisesAboveOneFoundByOne() {
        // a: 1/61 + 1/63 ; b: 1/62 + 1/62 ; d: 1/61 ; c: 1/63.
        val result = ReciprocalRankFusion.merge(listOf(listOf(a, b, c), listOf(d, b, a)), BIG_LIMIT)

        assertEquals(listOf(a, b, d, c), result)
    }

    @Test
    fun theRepeatedVerseBeatsTheSingleOneOfTheSameBestRank() {
        val result = ReciprocalRankFusion.merge(listOf(listOf(b, a), listOf(c, a)), BIG_LIMIT)

        assertEquals(listOf(a, b, c), result)
    }

    @Test
    fun equalScoresBreakByBestRankThenByVerseId() {
        // d: rank 1 in one list; c: rank 1 in the other. Same score, same best rank, so id order.
        assertEquals(
            listOf(c, d),
            ReciprocalRankFusion.merge(listOf(listOf(d), listOf(c)), BIG_LIMIT)
        )
        // k = 1: a at rank 2 twice = 2/3 ; b and c at rank 1 once = 1/2 each, so b before c by id.
        val byScore = ReciprocalRankFusion.merge(listOf(listOf(c, a), listOf(b, a)), BIG_LIMIT, 1)
        assertEquals(listOf(a, b, c), byScore)
    }

    @Test
    fun theVerseIdBreaksATieWhenTheInputIsInReverseIdOrder() {
        assertEquals(
            listOf(b, c),
            ReciprocalRankFusion.merge(listOf(listOf(c), listOf(b)), BIG_LIMIT)
        )
        val ascending = (1..5).flatMap { book -> (1..10).map { VerseId(book, 1, it) } }
        val reversed = ascending.reversed().map { listOf(it) }
        assertEquals(ascending, ReciprocalRankFusion.merge(reversed, BIG_LIMIT))
    }

    @Test
    fun theVerseIdTieBreakOrdersByBookThenChapterThenVerse() {
        val late = VerseId(2, 1, 1)
        val middle = VerseId(1, 2, 1)
        val early = VerseId(1, 1, 5)

        val result = ReciprocalRankFusion.merge(
            listOf(listOf(late), listOf(middle), listOf(early)),
            BIG_LIMIT
        )

        assertEquals(listOf(early, middle, late), result)
    }

    @Test
    fun aRepeatedIdInsideOneListKeepsItsFirstRank() {
        val repeated = ReciprocalRankFusion.merge(listOf(listOf(a, b, a)), BIG_LIMIT)
        val clean = ReciprocalRankFusion.merge(listOf(listOf(a, b)), BIG_LIMIT)

        assertEquals(clean, repeated)
        // a would win over c if its second occurrence were counted at rank 3 on top of rank 1.
        val twice = ReciprocalRankFusion.merge(listOf(listOf(a, a, a), listOf(c, d, a)), BIG_LIMIT)
        assertEquals(listOf(a, c, d), twice)
    }

    @Test
    fun theResultIsCutAtTheLimit() {
        val result = ReciprocalRankFusion.merge(listOf(listOf(a, b, c), listOf(d)), 2)

        assertEquals(listOf(a, d), result)
    }

    @Test
    fun invalidLimitOrKThrows() {
        expectIllegalArgument { ReciprocalRankFusion.merge(listOf(listOf(a)), 0) }
        expectIllegalArgument { ReciprocalRankFusion.merge(listOf(listOf(a)), BIG_LIMIT, 0) }
    }

    @Test
    fun emptyInputGivesNothing() {
        assertTrue(ReciprocalRankFusion.merge(emptyList(), BIG_LIMIT).isEmpty())
        assertTrue(
            ReciprocalRankFusion.merge(listOf(emptyList(), emptyList()), BIG_LIMIT).isEmpty()
        )
        assertEquals(
            listOf(a, b),
            ReciprocalRankFusion.merge(listOf(emptyList(), listOf(a, b)), BIG_LIMIT)
        )
    }

    @Test
    fun sameInputGivesSameOutput() {
        val rankings = listOf(listOf(a, b, c), listOf(c, d, a))

        assertEquals(
            ReciprocalRankFusion.merge(rankings, BIG_LIMIT),
            ReciprocalRankFusion.merge(rankings, BIG_LIMIT)
        )
    }

    private fun expectIllegalArgument(block: () -> Unit) {
        try {
            block()
            fail("expected IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().isNotEmpty())
        }
    }
}
