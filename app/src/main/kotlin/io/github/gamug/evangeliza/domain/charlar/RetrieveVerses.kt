package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.ranking.ExactRanks
import io.github.gamug.evangeliza.core.ranking.ReciprocalRankFusion
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.search.ExactSearchResult
import io.github.gamug.evangeliza.domain.search.SearchExactText
import io.github.gamug.evangeliza.domain.search.semantic.SearchSemantic
import io.github.gamug.evangeliza.domain.search.semantic.SemanticSearchResult
import io.github.gamug.evangeliza.domain.search.semantic.UnavailableReason
import io.github.gamug.evangeliza.domain.settings.SearchPreferences

/**
 * Domain layer (WI-029): the verses of one query, by meaning and by exact words, best first. Both searches use the
 * S-20 maximum of results as their limit. The verses carry no context yet: [BuildPassages] adds it after the queries
 * are merged.
 *
 * - Meaning search found: both lists are fused ([ReciprocalRankFusion.fuse], every exact match tied at rank 1). An
 *   exact list that was cut off is left out, because exact search returns Bible order and the first verses that hold
 *   a common word would rank level with the best meaning match. A question with too many words has no exact list.
 *   The fused list keeps every verse of both lists; no score threshold is used.
 * - Vectors not installed ([UnavailableReason.INDEX_NOT_INSTALLED]): the exact list alone, cut off or not, in the
 *   order returned.
 * - Any other reason, or a failed search: [QueryVerses.Unavailable].
 *
 * Never throws, except for cancellation.
 */
class RetrieveVerses(
    private val semantic: SearchSemantic,
    private val exact: SearchExactText,
    private val preferences: SearchPreferences
) {
    suspend operator fun invoke(query: String, versionCode: String): QueryVerses {
        val limit = preferences.maxResults()
        return when (val meaning = semantic(query, versionCode, limit)) {
            is SemanticSearchResult.Found -> {
                val exactResult = exactList(query, versionCode, limit)
                if (exactResult == null) {
                    QueryVerses.Unavailable
                } else {
                    fuse(meaning.matches.map { it.id }, exactResult)
                }
            }

            is SemanticSearchResult.Unavailable ->
                if (meaning.reason == UnavailableReason.INDEX_NOT_INSTALLED) {
                    exactAlone(query, versionCode, limit)
                } else {
                    QueryVerses.Unavailable
                }

            is SemanticSearchResult.Failed -> QueryVerses.Unavailable
        }
    }

    private fun fuse(semanticIds: List<VerseId>, exactResult: ExactSearchResult): QueryVerses {
        val exactIds = if (exactResult.cutOff || exactResult.tooManyWords) {
            emptyList()
        } else {
            exactResult.matches.map { it.id }
        }
        val total = maxOf(semanticIds.size + exactIds.size, 1)
        val fused = ReciprocalRankFusion.fuse(
            semanticIds,
            exactIds,
            total,
            exactRanks = ExactRanks.TIED
        )
        return QueryVerses.Found(fused.map { it.id })
    }

    private suspend fun exactAlone(query: String, versionCode: String, limit: Int): QueryVerses {
        val result = exactList(query, versionCode, limit) ?: return QueryVerses.Unavailable
        return QueryVerses.Found(result.matches.map { it.id })
    }

    /** The exact search, or null when the store could not be read. */
    private suspend fun exactList(
        query: String,
        versionCode: String,
        limit: Int
    ): ExactSearchResult? = try {
        exact(versionCode, query, limit)
    } catch (ignored: DomainException) {
        // The caller decides what a missing list means. Nothing is logged: the query is the Reader's own text.
        null
    }
}
