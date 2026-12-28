package io.github.gamug.evangeliza.core.ranking

import io.github.gamug.evangeliza.core.bible.VerseId

/**
 * One verse after fusing the semantic and exact-text lists. [semanticRank] and [exactRank] are the 1-based ranks used
 * in the fusion, or null when the verse was absent from that list.
 */
data class FusedVerse(
    val id: VerseId,
    val score: Double,
    val exactMatch: Boolean,
    val semanticRank: Int?,
    val exactRank: Int?
)

/** How the exact-text list is ranked: every match tied at rank 1, or by its position in the list. */
enum class ExactRanks { TIED, IN_ORDER }

private const val FIRST_RANK = 1
private const val UNIT = 1.0

/**
 * Reciprocal rank fusion of the semantic list and the exact-text list. It feeds only the retrieval of "Buscar en
 * detalle" and "Pensamiento profundo"; "Buscar" uses exact text and references only, with no vectors and no score
 * shown (FR-049).
 */
object ReciprocalRankFusion {
    /** Starting constant, to be tuned in WI-026. */
    const val DEFAULT_K = 60

    /**
     * Fuses both lists into at most [limit] verses, best first. A repeated id inside one list keeps its first rank.
     * Exact matches are all rank 1 with [ExactRanks.TIED] because exact search returns Bible order, not relevance.
     * Ties on score break by the smaller best rank, then by verse id.
     */
    fun fuse(
        semantic: List<VerseId>,
        exact: List<VerseId>,
        limit: Int,
        k: Int = DEFAULT_K,
        exactRanks: ExactRanks = ExactRanks.TIED
    ): List<FusedVerse> {
        require(limit >= 1) { "limit must be at least 1: $limit" }
        require(k >= 1) { "k must be at least 1: $k" }
        val semanticRanks = positions(semantic)
        val exactPositions = positions(exact)
        val exactUsed = when (exactRanks) {
            ExactRanks.TIED -> exactPositions.mapValues { FIRST_RANK }
            ExactRanks.IN_ORDER -> exactPositions
        }
        val fused = (semanticRanks.keys + exactUsed.keys).map { id ->
            build(id, semanticRanks[id], exactUsed[id], k)
        }
        return fused.sortedWith(ORDER).take(limit)
    }

    /**
     * Merges the rankings of several queries into at most [limit] verse ids, best first. Each verse scores the sum of
     * `1 / (k + rank)` over every list that holds it, so a verse several queries find rises; every list weighs the
     * same. A repeated id inside one list keeps its first rank. Ties on score break by the smaller best rank, then
     * by verse id.
     */
    fun merge(rankings: List<List<VerseId>>, limit: Int, k: Int = DEFAULT_K): List<VerseId> {
        require(limit >= 1) { "limit must be at least 1: $limit" }
        require(k >= 1) { "k must be at least 1: $k" }
        val scores = HashMap<VerseId, Double>()
        val best = HashMap<VerseId, Int>()
        for (ranking in rankings) {
            for ((id, rank) in positions(ranking)) {
                scores.merge(id, contribution(rank, k), Double::plus)
                best.merge(id, rank, ::minOf)
            }
        }
        return scores.keys
            .sortedWith(
                compareByDescending<VerseId> { scores.getValue(it) }
                    .thenBy { best.getValue(it) }
                    .thenBy { it }
            )
            .take(limit)
    }

    private fun positions(ids: List<VerseId>): Map<VerseId, Int> {
        val ranks = LinkedHashMap<VerseId, Int>()
        ids.forEachIndexed { index, id -> ranks.putIfAbsent(id, index + FIRST_RANK) }
        return ranks
    }

    private fun build(id: VerseId, semanticRank: Int?, exactRank: Int?, k: Int): FusedVerse {
        val score = contribution(semanticRank, k) + contribution(exactRank, k)
        return FusedVerse(id, score, exactRank != null, semanticRank, exactRank)
    }

    private fun contribution(rank: Int?, k: Int): Double = rank?.let { UNIT / (k + it) } ?: 0.0

    private fun bestRank(verse: FusedVerse): Int =
        listOfNotNull(verse.semanticRank, verse.exactRank).min()

    private val ORDER: Comparator<FusedVerse> =
        compareByDescending<FusedVerse> { it.score }.thenBy { bestRank(it) }.thenBy { it.id }
}
