package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.bible.VerseId

private const val FIELD_COUNT = 2
private const val COMMENT_PREFIX = "#"
private const val FIELD_SEPARATOR = '\t'
private const val ID_SEPARATOR = ';'
private const val RANGE_SEPARATOR = ".."
private const val RANGE_PARTS = 2

/** Why a search evaluation query set was rejected. */
enum class QuerySetError {
    FIELD_COUNT,
    BLANK_QUERY,
    PADDED_QUERY,
    NO_IDS,
    BAD_ID,
    BAD_RANGE,
    DUPLICATE_ID,
    DUPLICATE_QUERY,
    EMPTY_SET
}

/** Thrown for a malformed query set; [line] is the 1-based physical line, or 0 for the set. */
class QuerySetException(val reason: QuerySetError, val line: Int, cause: Throwable? = null) :
    IllegalArgumentException("line $line: $reason", cause)

/** One evaluation query with the verse ids that count as a right answer. */
data class EvalQuery(val query: String, val expected: List<VerseId>, val line: Int)

/**
 * Parses the tab separated query set of the search evaluation (FR-013, AC-FR013-02).
 *
 * The second field lists the expected verses separated by `;`. Each entry is a verse id
 * `book-chapter-verse` or a range inside one chapter `book-chapter-first..last` (both ends
 * included, for example `43-11-33..38`). A passage across chapters uses one range per chapter.
 * A verse listed twice, also through overlapping ranges, is rejected.
 */
object SearchQuerySetParser {
    fun parse(text: String): List<EvalQuery> {
        val parts = text.replace("\r\n", "\n").split('\n')
        val lines = if (parts.last().isEmpty()) parts.dropLast(1) else parts
        val entries = mutableListOf<EvalQuery>()
        lines.forEachIndexed { index, line ->
            if (!line.startsWith(COMMENT_PREFIX)) {
                val entry = parseLine(line, index + 1)
                if (entries.any { it.query == entry.query }) {
                    fail(QuerySetError.DUPLICATE_QUERY, entry.line)
                }
                entries.add(entry)
            }
        }
        if (entries.isEmpty()) fail(QuerySetError.EMPTY_SET, 0)
        return entries
    }

    private fun parseLine(line: String, number: Int): EvalQuery {
        val fields = line.split(FIELD_SEPARATOR)
        if (fields.size != FIELD_COUNT) fail(QuerySetError.FIELD_COUNT, number)
        val query = fields[0]
        if (query.isBlank()) fail(QuerySetError.BLANK_QUERY, number)
        if (query != query.trim()) fail(QuerySetError.PADDED_QUERY, number)
        return EvalQuery(query, parseIds(fields[1], number), number)
    }

    private fun parseIds(field: String, number: Int): List<VerseId> {
        if (field.isEmpty()) fail(QuerySetError.NO_IDS, number)
        val ids = field.split(ID_SEPARATOR).flatMap { parseToken(it, number) }
        if (ids.toSet().size != ids.size) fail(QuerySetError.DUPLICATE_ID, number)
        return ids
    }

    private fun parseToken(token: String, number: Int): List<VerseId> {
        if (!token.contains(RANGE_SEPARATOR)) return listOf(parseId(token, number))
        val parts = token.split(RANGE_SEPARATOR)
        if (parts.size != RANGE_PARTS) fail(QuerySetError.BAD_RANGE, number)
        val first = parseId(parts[0], number)
        val last = parts[1].toIntOrNull()
        if (last == null || last < first.verse) fail(QuerySetError.BAD_RANGE, number)
        return (first.verse..last).map { VerseId(first.book, first.chapter, it) }
    }

    private fun parseId(raw: String, number: Int): VerseId = try {
        VerseId.parse(raw)
    } catch (e: IllegalArgumentException) {
        throw QuerySetException(QuerySetError.BAD_ID, number, e)
    }

    private fun fail(reason: QuerySetError, line: Int): Nothing =
        throw QuerySetException(reason, line)
}
