package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.text.TextNormalizer

/**
 * Domain layer (WI-029): the search queries a provider wrote in a query-expansion answer, one per line.
 *
 * Each line loses its leading bullets, dashes, asterisks and numbering (`1.`, `1)`) and the quotes around it, and is
 * trimmed. A line is dropped when it is blank, when it is longer than [RetrievalLimits.MAX_QUERY_CHARACTERS], when it
 * has no letter or digit, when it repeats an earlier line, or when it equals one of the [exclude] texts (the question
 * and the queries of earlier rounds); equality is checked after [TextNormalizer.normalize]. At most
 * [RetrievalLimits.MAX_QUERIES_PER_ROUND] usable lines are kept, in the order written. Nothing usable gives an empty
 * list. The queries are the Reader's own words, so nothing here logs.
 */
object ExpandedQueries {
    private val LEADING = Regex("^(?:[\\s\\-*\\u2022\\u2013\\u2014]+|\\d+[.)](?:\\s|$))+")
    private const val QUOTES = "\"'\u00AB\u00BB\u201C\u201D\u2018\u2019"

    fun parse(answerText: String, exclude: Collection<String> = emptyList()): List<String> {
        val seen = exclude.mapTo(HashSet()) { TextNormalizer.normalize(it) }
        val queries = ArrayList<String>()
        for (line in answerText.lineSequence()) {
            if (queries.size >= RetrievalLimits.MAX_QUERIES_PER_ROUND) break
            val query = clean(line)
            if (usable(query) && seen.add(TextNormalizer.normalize(query))) queries.add(query)
        }
        return queries
    }

    private fun clean(line: String): String =
        line.trim().trim { it in QUOTES }.replace(LEADING, "").trim().trim { it in QUOTES }.trim()

    private fun usable(query: String): Boolean = query.isNotEmpty() &&
        query.length <= RetrievalLimits.MAX_QUERY_CHARACTERS &&
        query.any { it.isLetterOrDigit() }
}
