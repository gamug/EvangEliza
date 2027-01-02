package io.github.gamug.evangeliza.data.graph

import io.github.gamug.evangeliza.domain.graph.GraphClaim
import io.github.gamug.evangeliza.domain.graph.GraphClaimQueries
import io.github.gamug.evangeliza.domain.graph.GraphLimits
import io.github.gamug.evangeliza.domain.graph.GraphPredicate

private const val SELECT_CLAIM =
    "SELECT c.id, c.predicate, c.subject, c.object, c.votes, c.score, c.source FROM claim c "
private const val BEST_FIRST =
    " ORDER BY c.score IS NULL, c.score DESC, c.votes IS NULL, c.votes DESC, c.id LIMIT ?"
private const val BACKING_CHUNK = 500

/** The claim queries of P, with the row order of P (ids stand for the IRIs that P sorts by). */
internal class SqliteClaimQueries(private val query: GraphQuery) : GraphClaimQueries {
    override fun claimsFor(subject: Long, predicate: GraphPredicate, obj: Long): List<GraphClaim> =
        claims(
            SELECT_CLAIM + "WHERE c.subject = ? AND c.predicate = ? AND c.object = ? ORDER BY c.id",
            listOf(subject, predicate.code, obj)
        )

    override fun claimsFrom(
        subject: Long,
        predicates: Collection<GraphPredicate>,
        limit: Int
    ): List<GraphClaim> {
        val wanted = codes(predicates)
        return if (wanted.isEmpty()) {
            emptyList()
        } else {
            claims(
                SELECT_CLAIM + "WHERE c.subject = ? AND c.predicate IN (${marks(wanted.size)}) " +
                    "ORDER BY c.predicate, c.object, c.id LIMIT ?",
                listOf(subject) + wanted + limit
            )
        }
    }

    override fun claimsToNode(
        obj: Long,
        predicates: Collection<GraphPredicate>,
        limit: Int
    ): List<GraphClaim> {
        val wanted = codes(predicates)
        return if (wanted.isEmpty()) {
            emptyList()
        } else {
            claims(
                SELECT_CLAIM + "WHERE c.object = ? AND c.predicate IN (${marks(wanted.size)}) " +
                    "ORDER BY c.predicate, c.subject, c.id LIMIT ?",
                listOf(obj) + wanted + clamped(limit, GraphLimits.CLAIMS_MAXIMUM)
            )
        }
    }

    override fun claimBacking(claim: Long): List<Long> =
        query.list("SELECT passage FROM backing WHERE claim = ? ORDER BY passage", listOf(claim)) {
            it.long()
        }

    override fun claimsToRange(
        from: Long,
        to: Long,
        predicates: Collection<GraphPredicate>?,
        limit: Int
    ): List<GraphClaim> = if (from > to) {
        emptyList()
    } else {
        val wanted = codes(predicates.orEmpty())
        val backedBy =
            "WHERE c.id IN (SELECT b.claim FROM backing b JOIN passage p ON p.id = b.passage " +
                "WHERE p.from_ordinal <= ? AND p.to_ordinal >= ?)"
        claims(
            SELECT_CLAIM + backedBy + predicateFilter(wanted) + BEST_FIRST,
            listOf(to, from) + wanted + clamped(limit, GraphLimits.CLAIMS_MAXIMUM)
        )
    }

    override fun claimsToObject(
        from: Long,
        to: Long,
        predicates: Collection<GraphPredicate>?,
        limit: Int,
        inside: Boolean
    ): List<GraphClaim> = if (from > to) {
        emptyList()
    } else {
        val wanted = codes(predicates.orEmpty())
        val bounds =
            if (inside) {
                "from_ordinal >= ? AND to_ordinal <= ?"
            } else {
                "from_ordinal <= ? AND to_ordinal >= ?"
            }
        val bound = if (inside) listOf(from, to) else listOf(to, from)
        claims(
            SELECT_CLAIM + "WHERE c.object IN (SELECT id FROM passage WHERE $bounds)" +
                predicateFilter(wanted) + BEST_FIRST,
            bound + wanted + clamped(limit, GraphLimits.CLAIMS_MAXIMUM)
        )
    }

    private fun predicateFilter(wanted: List<Int>): String =
        if (wanted.isEmpty()) "" else " AND c.predicate IN (${marks(wanted.size)})"

    private fun claims(sql: String, args: List<Any>): List<GraphClaim> {
        val rows =
            query.list(sql, args) {
                GraphClaim(
                    id = it.long(),
                    predicate = predicateOf(it.int()),
                    subject = it.long(),
                    obj = it.long(),
                    passages = emptyList(),
                    votes = it.intOrNull(),
                    score = it.doubleOrNull(),
                    source = it.long()
                )
            }
        val backing = backing(rows.map { it.id })
        return rows.map { it.copy(passages = backing[it.id].orEmpty()) }
    }

    /** The backing passages of many claims in few queries, each list by passage id. */
    private fun backing(claims: List<Long>): Map<Long, List<Long>> =
        claims.chunked(BACKING_CHUNK).flatMap { chunk ->
            query.list(
                "SELECT claim, passage FROM backing WHERE claim IN (${marks(
                    chunk.size
                )}) ORDER BY claim, passage",
                chunk
            ) { it.long() to it.long() }
        }.groupBy({ it.first }, { it.second })
}
