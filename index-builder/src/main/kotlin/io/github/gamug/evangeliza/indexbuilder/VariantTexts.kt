package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.bible.BibleCsvRow
import io.github.gamug.evangeliza.core.text.TextNormalizer
import io.github.gamug.evangeliza.core.tokenizer.passageInput as e5PassageInput
import io.github.gamug.evangeliza.core.tokenizer.queryInput as e5QueryInput

private const val CONTEXT_1_RADIUS = 1
private const val CONTEXT_2_RADIUS = 2

/** The full E5 input strings of each experimental recipe (TASK-091). Prefixes are included. */
object VariantTexts {
    /** One input per row, in row order. [rows] must be in Bible order. */
    fun passageInputs(format: PassageFormat, rows: List<BibleCsvRow>): List<String> =
        when (format) {
            PassageFormat.RAW -> rows.map { e5PassageInput(it.text) }

            PassageFormat.QUERY_PREFIXED -> rows.map { e5QueryInput(it.text) }

            PassageFormat.NORMALIZED ->
                rows.map { e5PassageInput(TextNormalizer.normalize(it.text)) }

            PassageFormat.REFERENCE ->
                rows.map {
                    val id = it.verseId
                    e5PassageInput("${it.bookName} ${id.chapter}:${id.verse}. ${it.text}")
                }

            PassageFormat.CONTEXT_1 -> contexts(rows, CONTEXT_1_RADIUS)

            PassageFormat.CONTEXT_2 -> contexts(rows, CONTEXT_2_RADIUS)
        }

    /** The query input of [format]; the query is trimmed first. */
    fun queryInput(format: QueryFormat, query: String): String {
        val trimmed = query.trim()
        return when (format) {
            QueryFormat.QUERY_PREFIX -> e5QueryInput(trimmed)
            QueryFormat.PASSAGE_PREFIX -> e5PassageInput(trimmed)
            QueryFormat.NORMALIZED -> e5QueryInput(TextNormalizer.normalize(trimmed))
        }
    }

    private fun contexts(rows: List<BibleCsvRow>, radius: Int): List<String> =
        rows.indices.map { e5PassageInput(window(rows, it, radius)) }

    private fun window(rows: List<BibleCsvRow>, center: Int, radius: Int): String {
        val id = rows[center].verseId
        fun sameChapter(index: Int) =
            rows[index].verseId.book == id.book && rows[index].verseId.chapter == id.chapter
        var first = center
        while (first > center - radius && first > 0 && sameChapter(first - 1)) first--
        var last = center
        while (last < center + radius && last < rows.lastIndex && sameChapter(last + 1)) last++
        return (first..last).joinToString(" ") { rows[it].text }
    }
}
