package io.github.gamug.evangeliza.domain.search

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.text.WordSpan

/** Domain layer: a verse found by an exact search; [marks] are spans of the verbatim [text]. */
data class ExactMatch(
    val versionCode: String,
    val id: VerseId,
    val text: String,
    val marks: List<WordSpan>
)

/**
 * Domain layer: the outcome of an exact search. [cutOff] is true when more verses matched than were returned.
 * [tooManyWords] is true when the query had more than [ExactSearchLimits.MAX_QUERY_WORDS] distinct words.
 */
data class ExactSearchResult(
    val matches: List<ExactMatch>,
    val cutOff: Boolean,
    val tooManyWords: Boolean = false
) {
    companion object {
        val EMPTY = ExactSearchResult(emptyList(), cutOff = false)
    }
}

/** Domain layer: limits of the exact search. */
object ExactSearchLimits {
    const val DEFAULT_LIMIT = 15
    const val MAX_QUERY_WORDS = 32
}
