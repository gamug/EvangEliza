package io.github.gamug.evangeliza.domain.search

import io.github.gamug.evangeliza.core.text.TextNormalizer
import io.github.gamug.evangeliza.core.text.WordMarker

/** Domain layer (FR-038): the verses of one version that hold every word of a query, in any order. */
class SearchExactText(private val repository: ExactTextRepository) {
    suspend operator fun invoke(
        versionCode: String,
        query: String,
        limit: Int = ExactSearchLimits.DEFAULT_LIMIT
    ): ExactSearchResult {
        require(limit >= 1) { "limit must be at least 1" }
        val words = TextNormalizer.normalize(query).split(' ').filter { it.isNotEmpty() }.distinct()
        return when {
            words.isEmpty() -> ExactSearchResult.EMPTY

            words.size > ExactSearchLimits.MAX_QUERY_WORDS -> ExactSearchResult.EMPTY.copy(
                tooManyWords = true
            )

            else -> find(versionCode, words, limit)
        }
    }

    private suspend fun find(
        versionCode: String,
        words: List<String>,
        limit: Int
    ): ExactSearchResult {
        val rows = repository.findVerses(versionCode, words, limit + 1)
        val wordSet = words.toSet()
        val matches = rows.take(limit).map {
            ExactMatch(versionCode, it.id, it.text, WordMarker.marks(it.text, wordSet))
        }
        return ExactSearchResult(matches, cutOff = rows.size > limit)
    }
}
