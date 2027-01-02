package io.github.gamug.evangeliza.data.graph

import io.github.gamug.evangeliza.domain.graph.GraphLimits
import io.github.gamug.evangeliza.domain.graph.GraphLocation
import io.github.gamug.evangeliza.domain.graph.GraphOrdinals
import io.github.gamug.evangeliza.domain.graph.GraphPlaceMatches
import io.github.gamug.evangeliza.domain.graph.GraphPlaceQueries
import io.github.gamug.evangeliza.domain.graph.GraphSource

private const val SELECT_LOCATION =
    "SELECT l.node, l.latitude, l.longitude, l.confidence, l.tipnr_tag FROM location l "
private const val MOST_CONFIDENT_FIRST =
    " ORDER BY l.confidence IS NULL, l.confidence DESC, l.node LIMIT ?"
private const val SELECT_SOURCE =
    "SELECT s.id, s.iri, s.label, s.licence, s.attribution, s.url FROM source s "

/** The passage, source and place queries of P, with the row order of P. */
internal class SqlitePlaceQueries(private val query: GraphQuery) : GraphPlaceQueries {
    override fun passageRange(passage: Long): GraphOrdinals? =
        query.list("SELECT from_ordinal, to_ordinal FROM passage WHERE id = ?", listOf(passage)) {
            GraphOrdinals(it.long(), it.long())
        }.firstOrNull()

    // P does not clamp this limit: 0 gives nothing, and a negative limit is no limit in SQLite.
    override fun passagesIn(from: Long, to: Long, limit: Int): List<Long> = query.list(
        "SELECT id FROM passage WHERE from_ordinal <= ? AND to_ordinal >= ? " +
            "ORDER BY from_ordinal, to_ordinal, id LIMIT ?",
        listOf(to, from, limit)
    ) { it.long() }

    override fun source(source: Long): GraphSource? =
        query.list(SELECT_SOURCE + "WHERE s.id = ?", listOf(source), ::readSource).firstOrNull()

    override fun location(node: Long): GraphLocation? =
        query.list(SELECT_LOCATION + "WHERE l.node = ?", listOf(node), ::readLocation).firstOrNull()

    override fun locationsByTag(tag: String, limit: Int): List<GraphLocation> = if (tag.isEmpty()) {
        emptyList()
    } else {
        query.list(
            SELECT_LOCATION + "WHERE l.tipnr_tag = ?" + MOST_CONFIDENT_FIRST,
            listOf(tag, clamped(limit, GraphLimits.LOCATIONS_MAXIMUM)),
            ::readLocation
        )
    }

    override fun placeMatchLocations(place: Long, limit: Int): GraphPlaceMatches {
        val found =
            query.list("SELECT claims, source FROM place_match WHERE place = ?", listOf(place)) {
                it.int() to it.long()
            }.firstOrNull()
        val locations =
            query.list(
                SELECT_LOCATION +
                    "JOIN place_match_location m ON m.location = l.node WHERE m.place = ?" +
                    MOST_CONFIDENT_FIRST,
                listOf(place, clamped(limit, GraphLimits.LOCATIONS_MAXIMUM)),
                ::readLocation
            )
        return GraphPlaceMatches(found?.first ?: 0, locations, found?.second)
    }

    override fun locationSource(node: Long): GraphSource? = query.list(
        SELECT_SOURCE + "JOIN location l ON l.source = s.id WHERE l.node = ?",
        listOf(node),
        ::readSource
    ).firstOrNull()

    private fun readSource(row: Row) = GraphSource(
        id = row.long(),
        iri = row.string(),
        name = row.string(),
        licence = row.string(),
        attribution = row.string(),
        url = row.stringOrNull()
    )

    private fun readLocation(row: Row) = GraphLocation(
        node = row.long(),
        latitude = row.double(),
        longitude = row.double(),
        confidence = row.doubleOrNull(),
        tipnrTag = row.stringOrNull()
    )
}
