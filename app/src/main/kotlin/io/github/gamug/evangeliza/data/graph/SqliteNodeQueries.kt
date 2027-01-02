package io.github.gamug.evangeliza.data.graph

import io.github.gamug.evangeliza.domain.graph.GraphCounts
import io.github.gamug.evangeliza.domain.graph.GraphEdge
import io.github.gamug.evangeliza.domain.graph.GraphLabelMatch
import io.github.gamug.evangeliza.domain.graph.GraphNameMatch
import io.github.gamug.evangeliza.domain.graph.GraphNodeQueries
import io.github.gamug.evangeliza.domain.graph.GraphPredicate

/** The node queries of P, with the row order of P. */
internal class SqliteNodeQueries(private val query: GraphQuery) : GraphNodeQueries {
    private val labels = SqliteLabelSearch(query)

    override fun chainable(): List<GraphPredicate> = GraphPredicate.chainable

    override fun neighbours(node: Long, predicates: Collection<GraphPredicate>): List<GraphEdge> {
        val wanted = codes(predicates)
        return if (wanted.isEmpty()) {
            emptyList()
        } else {
            query.list(
                "SELECT DISTINCT subject, predicate, object FROM edge WHERE subject = ? " +
                    "AND predicate IN (${marks(wanted.size)}) ORDER BY predicate, object",
                listOf(node) + wanted
            ) { GraphEdge(it.long(), predicateOf(it.int()), it.long()) }
        }
    }

    override fun nameMatches(node: Long): List<GraphNameMatch> = query.list(
        "SELECT DISTINCT subject, target, method, ambiguous, candidate_count, source " +
            "FROM name_match " +
            "WHERE subject = ? OR target = ? ORDER BY subject, target, method",
        listOf(node, node)
    ) {
        GraphNameMatch(
            subject = it.long(),
            target = it.long(),
            method = it.string(),
            ambiguous = it.int() != 0,
            candidateCount = it.int(),
            source = it.long()
        )
    }

    override fun findLabels(
        text: String,
        kinds: Collection<String>?,
        limit: Int
    ): List<GraphLabelMatch> = labels.find(text, kinds, limit)

    // The exporter writes the labels of a node in the order of P's shards, so the first row is P's first label.
    override fun label(node: Long): String? =
        query.list("SELECT text FROM label WHERE node = ? ORDER BY rowid LIMIT 1", listOf(node)) {
            it.string()
        }.firstOrNull()

    override fun describedNode(description: Long): Long? = query.list(
        "SELECT node FROM describes WHERE description = ? ORDER BY node LIMIT 1",
        listOf(description)
    ) {
        it.long()
    }.firstOrNull()

    override fun counts(): GraphCounts = query.list(
        "SELECT (SELECT count(DISTINCT node) FROM location), (SELECT count(DISTINCT description) FROM describes)"
    ) { GraphCounts(locations = it.long(), descriptions = it.long()) }.single()
}
