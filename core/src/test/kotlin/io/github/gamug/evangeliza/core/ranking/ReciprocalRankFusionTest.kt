package io.github.gamug.evangeliza.core.ranking

import io.github.gamug.evangeliza.core.bible.VerseId
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

private const val DELTA = 1e-12
private const val K = 60
private const val BIG_LIMIT = 100
private const val SEEDS = 50
private const val POOL = 12
private const val MAX_LIST = 10

private fun v(verse: Int) = VerseId(1, 1, verse)

class ReciprocalRankFusionTest {
    private val a = v(1)
    private val b = v(2)
    private val c = v(3)
    private val d = v(4)

    @Test
    fun handComputedExampleWithTiedExactRanks() {
        val result = ReciprocalRankFusion.fuse(listOf(a, b, c), listOf(c, d), BIG_LIMIT, K)

        assertEquals(listOf(c, a, d, b), result.map { it.id })
        assertEquals(1.0 / 63 + 1.0 / 61, result[0].score, DELTA)
        assertEquals(1.0 / 61, result[1].score, DELTA)
        assertEquals(1.0 / 61, result[2].score, DELTA)
        assertEquals(1.0 / 62, result[3].score, DELTA)
        assertEquals(3, result[0].semanticRank)
        assertEquals(1, result[0].exactRank)
    }

    @Test
    fun idInBothListsRanksAboveSingleListIdsAndIsFlaggedExact() {
        val result = ReciprocalRankFusion.fuse(listOf(a, b), listOf(b), BIG_LIMIT)

        assertEquals(b, result.first().id)
        assertTrue(result.first().exactMatch)
        assertFalse(result.last().exactMatch)
        assertNull(result.last().exactRank)
    }

    @Test
    fun noIdAppearsTwiceAndFirstRankWins() {
        val result = ReciprocalRankFusion.fuse(listOf(a, b, a), listOf(c, c, a), BIG_LIMIT)

        assertEquals(3, result.size)
        assertEquals(3, result.map { it.id }.toSet().size)
        val first = result.single { it.id == a }
        assertEquals(1, first.semanticRank)
        assertEquals(1, first.exactRank)
        val inOrder = ReciprocalRankFusion.fuse(
            emptyList(),
            listOf(c, c, a),
            BIG_LIMIT,
            K,
            ExactRanks.IN_ORDER
        )
        assertEquals(1, inOrder.single { it.id == c }.exactRank)
        assertEquals(3, inOrder.single { it.id == a }.exactRank)
    }

    @Test
    fun resultsAreCappedAtLimit() {
        val result = ReciprocalRankFusion.fuse(listOf(a, b, c), listOf(d), 2)

        assertEquals(2, result.size)
    }

    @Test
    fun invalidLimitOrKThrows() {
        expectIllegalArgument { ReciprocalRankFusion.fuse(listOf(a), emptyList(), 0) }
        expectIllegalArgument { ReciprocalRankFusion.fuse(listOf(a), emptyList(), BIG_LIMIT, 0) }
    }

    @Test
    fun tieBreakIsBestRankThenVerseId() {
        // a: semantic rank 1 -> 1/61 ; d: exact rank 1 (tied) -> 1/61 ; same score, same best rank, id order.
        val tiedByRank = ReciprocalRankFusion.fuse(listOf(d), listOf(a), BIG_LIMIT)
        assertEquals(listOf(a, d), tiedByRank.map { it.id })

        // Equal score from different rank pairs cannot differ in best rank for k fixed, so use k to build one:
        // semantic rank 2 alone vs exact IN_ORDER rank 2 alone: equal score, equal best rank, id order.
        val inOrder = ReciprocalRankFusion.fuse(
            listOf(c, b),
            listOf(a, d),
            BIG_LIMIT,
            K,
            ExactRanks.IN_ORDER
        )
        assertEquals(listOf(a, c, b, d), inOrder.map { it.id })
    }

    @Test
    fun sameInputGivesSameOutput() {
        val first = ReciprocalRankFusion.fuse(listOf(a, b, c), listOf(c, d, a), BIG_LIMIT)
        val second = ReciprocalRankFusion.fuse(listOf(a, b, c), listOf(c, d, a), BIG_LIMIT)

        assertEquals(first, second)
    }

    @Test
    fun emptyInputs() {
        assertTrue(ReciprocalRankFusion.fuse(emptyList(), emptyList(), BIG_LIMIT).isEmpty())
        val onlySemantic = ReciprocalRankFusion.fuse(listOf(a, b), emptyList(), BIG_LIMIT)
        assertEquals(listOf(a, b), onlySemantic.map { it.id })
        assertFalse(onlySemantic.any { it.exactMatch })
        val onlyExact = ReciprocalRankFusion.fuse(emptyList(), listOf(b, a), BIG_LIMIT)
        assertEquals(listOf(a, b), onlyExact.map { it.id })
        assertTrue(onlyExact.all { it.exactMatch && it.semanticRank == null })
    }

    @Test
    fun tiedAndInOrderDiffer() {
        val tied = ReciprocalRankFusion.fuse(
            emptyList(),
            listOf(b, a),
            BIG_LIMIT,
            K,
            ExactRanks.TIED
        )
        val inOrder = ReciprocalRankFusion.fuse(
            emptyList(),
            listOf(b, a),
            BIG_LIMIT,
            K,
            ExactRanks.IN_ORDER
        )

        assertEquals(listOf(1, 1), tied.map { it.exactRank })
        assertEquals(listOf(a, b), tied.map { it.id })
        assertEquals(listOf(b, a), inOrder.map { it.id })
        assertEquals(listOf(1, 2), inOrder.map { it.exactRank })
        assertEquals(1.0 / 62, inOrder[1].score, DELTA)
    }

    @Test
    fun randomListsKeepTheInvariants() {
        for (seed in 0 until SEEDS) {
            val random = Random(seed)
            val semantic = randomList(random)
            val exact = randomList(random)
            val limit = random.nextInt(1, POOL + 1)
            val union = (semantic + exact).toSet()

            for (mode in ExactRanks.entries) {
                val result = ReciprocalRankFusion.fuse(semantic, exact, limit, K, mode)

                assertEquals(result.map { it.id }.toSet().size, result.size)
                assertTrue(exact.toSet().containsAll(result.filter { it.exactMatch }.map { it.id }))
                assertTrue(result.filter { it.id in exact }.all { it.exactMatch })
                assertTrue(result.zipWithNext().all { (x, y) -> x.score >= y.score })
                assertTrue(union.containsAll(result.map { it.id }))
                assertEquals(minOf(limit, union.size), result.size)
            }
        }
    }

    private fun randomList(random: Random): List<VerseId> =
        List(random.nextInt(0, MAX_LIST + 1)) { v(random.nextInt(1, POOL + 1)) }

    private fun expectIllegalArgument(block: () -> Unit) {
        try {
            block()
            fail("expected IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message.orEmpty().isNotEmpty())
        }
    }
}
