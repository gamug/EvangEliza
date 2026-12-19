package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.bible.BibleCsvRow
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.text.TextNormalizer

/**
 * Exact-text retrieval over the rows of one version: the verses that hold every distinct word of the query, as whole
 * words, in any order. [rows] must be in Bible order, which `BibleCsvReader` enforces. Mirrors `ExactScanSql` and
 * `SearchExactText` in the app.
 */
class ExactTextScanner(rows: List<BibleCsvRow>) : ExactRetriever {
    private val ids: List<VerseId> = rows.map { it.verseId }
    private val padded: List<String> = rows.map { " ${TextNormalizer.normalize(it.text)} " }

    val verseIds: Set<VerseId> = ids.toSet()
    val size: Int get() = ids.size

    override fun matches(query: String, limit: Int): List<VerseId> {
        require(limit >= 1) { "limit must be at least 1: $limit" }
        val words = TextNormalizer.normalize(query).split(' ').filter { it.isNotEmpty() }.distinct()
        return when {
            words.isEmpty() || words.size > MAX_QUERY_WORDS -> emptyList()

            else ->
                ids.indices
                    .filter { row -> words.all { padded[row].contains(" $it ") } }
                    .map { ids[it] }
                    .take(limit)
        }
    }
}
