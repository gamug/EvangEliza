package io.github.gamug.evangeliza.data.graph

import io.github.gamug.evangeliza.core.graph.GraphFold
import io.github.gamug.evangeliza.domain.graph.GraphLabelMatch
import io.github.gamug.evangeliza.domain.graph.GraphLimits

/**
 * P's `find_labels`: the nodes whose label holds the text, ignoring case and accents. The rank is exact (0),
 * prefix (1) or contains (2); a node keeps its best label, the shortest on a tie of rank; the rows are ordered by
 * that key and then by id. The folded label is read from the `folded` column that the exporter computed with
 * P's fold, so only the text that is searched for is folded here.
 */
internal class SqliteLabelSearch(private val query: GraphQuery) {
    fun find(text: String, kinds: Collection<String>?, limit: Int): List<GraphLabelMatch> {
        val needle = GraphFold.trimmed(GraphFold.fold(text))
        val wanted = kinds.orEmpty().filter { it.isNotEmpty() }.toSortedSet().toList()
        return if (needle.isEmpty()) {
            emptyList()
        } else {
            val escaped = needle.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
            val args =
                listOf(needle, "$escaped%", "%$escaped%") + wanted +
                    clamped(limit, GraphLimits.LABELS_MAXIMUM)
            query.list(sql(wanted.size), args) {
                GraphLabelMatch(it.long(), it.string(), it.string())
            }
        }
    }

    private fun sql(kindCount: Int): String {
        val filter = if (kindCount == 0) "" else " WHERE kind IN (${marks(kindCount)})"
        return "SELECT node, text, kind, " +
            "min(printf('%d %06d %s', rank, length(text), text)) AS key FROM (" +
            "SELECT l.node AS node, l.text AS text, " +
            "CASE WHEN trim(l.folded) = ? THEN 0 " +
            "WHEN trim(l.folded) LIKE ? ESCAPE '\\' THEN 1 ELSE 2 END AS rank, " +
            "CASE WHEN n.kind = 'term' THEN 'other' ELSE n.kind END AS kind " +
            "FROM label l JOIN node n ON n.id = l.node WHERE l.folded LIKE ? ESCAPE '\\')" +
            filter + " GROUP BY node ORDER BY key, node LIMIT ?"
    }
}
