package io.github.gamug.evangeliza.data.graph

import io.github.gamug.evangeliza.domain.graph.GraphClaim
import io.github.gamug.evangeliza.domain.graph.GraphClaimQueries
import io.github.gamug.evangeliza.domain.graph.GraphLimits
import io.github.gamug.evangeliza.domain.graph.GraphNodeQueries
import io.github.gamug.evangeliza.domain.graph.GraphPlaceQueries
import io.github.gamug.evangeliza.domain.graph.GraphPredicate
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonPrimitive

/** The handlers of the claim queries. */
internal class ClaimHandlers(private val store: GraphClaimQueries, ids: ParityIds) {
    private val records = RecordValues(ids)

    val byMethod: Map<String, ParityHandler> =
        mapOf(
            "claims_for" to ::claimsFor,
            "claims_from" to ::claimsFrom,
            "claims_to_node" to ::claimsToNode,
            "claim_backing" to ::claimBacking,
            "claims_to_range" to ::claimsToRange,
            "claims_to_object" to ::claimsToObject
        )

    private fun outcome(found: List<GraphClaim>, expected: JsonElement): Outcome {
        val kept = records.claims(expected)
        return Outcome(StoreValues.claims(found), kept.claims, kept.dropped)
    }

    private fun claimsFor(args: ParityArgs, expected: JsonElement): Outcome = outcome(
        store.claimsFor(args.node("subject"), args.predicate("predicate"), args.node("obj")),
        expected
    )

    private fun claimsFrom(args: ParityArgs, expected: JsonElement): Outcome = outcome(
        store.claimsFrom(
            args.node("subject"),
            args.predicates("predicates").orEmpty(),
            args.limit(GraphLimits.CLAIMS_FROM)
        ),
        expected
    )

    private fun claimsToNode(args: ParityArgs, expected: JsonElement): Outcome = outcome(
        store.claimsToNode(
            args.node("obj"),
            args.predicates("predicates").orEmpty(),
            args.limit(GraphLimits.CLAIMS_TO_NODE)
        ),
        expected
    )

    private fun claimBacking(args: ParityArgs, expected: JsonElement): Outcome =
        Outcome(store.claimBacking(args.claim("claim_iri")), records.nodes(expected))

    private fun claimsToRange(args: ParityArgs, expected: JsonElement): Outcome = outcome(
        store.claimsToRange(
            args.clampedOrdinal("from_ordinal"),
            args.clampedOrdinal("to_ordinal"),
            args.predicates("predicates"),
            args.limit(GraphLimits.CLAIMS_TO_PASSAGE)
        ),
        expected
    )

    private fun claimsToObject(args: ParityArgs, expected: JsonElement): Outcome = outcome(
        store.claimsToObject(
            args.clampedOrdinal("from_ordinal"),
            args.clampedOrdinal("to_ordinal"),
            args.predicates("predicates"),
            args.limit(GraphLimits.CLAIMS_TO_PASSAGE),
            args.flag("inside")
        ),
        expected
    )
}

/** The handlers of the node queries. */
internal class NodeHandlers(private val store: GraphNodeQueries, private val ids: ParityIds) {
    private val records = RecordValues(ids)

    val byMethod: Map<String, ParityHandler> =
        mapOf(
            "chainable" to { _, expected -> chainable(expected) },
            "neighbours" to ::neighbours,
            "name_matches" to ::nameMatches,
            "find_labels" to ::findLabels,
            "label" to ::label,
            "described_node" to ::describedNode,
            "counts" to { _, expected -> counts(expected) }
        )

    private fun chainable(expected: JsonElement): Outcome = Outcome(
        store.chainable().map { it.code },
        expected.jsonArray.map { ids.predicate(it.jsonPrimitive.content).code }
    )

    // The edges of a predicate that the exporter drops (crossReference) are not in the graph: its claims stay.
    private fun neighbours(args: ParityArgs, expected: JsonElement): Outcome {
        val wanted = args.predicates("properties").orEmpty()
        val all = records.edges(expected) as List<*>
        val kept = all.filter {
            (it as Map<*, *>)["predicate"] !=
                GraphPredicate.CrossReference.code.toLong()
        }
        return Outcome(
            StoreValues.edges(store.neighbours(args.node("iri"), wanted)),
            kept,
            all.size - kept.size
        )
    }

    private fun nameMatches(args: ParityArgs, expected: JsonElement): Outcome = Outcome(
        StoreValues.nameMatches(store.nameMatches(args.node("iri"))),
        records.nameMatches(expected)
    )

    private fun findLabels(args: ParityArgs, expected: JsonElement): Outcome = Outcome(
        StoreValues.labelMatches(
            store.findLabels(
                args.text("text"),
                args.kinds("kinds"),
                args.limit(GraphLimits.LABELS)
            )
        ),
        records.labelMatches(expected)
    )

    private fun label(args: ParityArgs, expected: JsonElement): Outcome =
        Outcome(store.label(args.node("iri")), records.text(expected))

    private fun describedNode(args: ParityArgs, expected: JsonElement): Outcome =
        Outcome(store.describedNode(args.node("description")), records.node(expected))

    private fun counts(expected: JsonElement): Outcome =
        Outcome(StoreValues.counts(store.counts()), records.counts(expected))
}

/** The handlers of the passage, source and place queries. */
internal class PlaceHandlers(private val store: GraphPlaceQueries, private val ids: ParityIds) {
    private val records = RecordPlaceValues(ids)
    private val nodes = RecordValues(ids)

    val byMethod: Map<String, ParityHandler> =
        mapOf(
            "passage_range" to ::passageRange,
            "passages_in" to ::passagesIn,
            "source" to ::source,
            "location" to ::location,
            "locations_by_tag" to ::locationsByTag,
            "place_match_locations" to ::placeMatchLocations,
            "location_source" to ::locationSource
        )

    private fun passageRange(args: ParityArgs, expected: JsonElement): Outcome = Outcome(
        StoreValues.ordinals(store.passageRange(args.node("iri"))),
        nodes.ordinals(expected)
    )

    private fun passagesIn(args: ParityArgs, expected: JsonElement): Outcome = Outcome(
        store.passagesIn(
            args.ordinal("from_ordinal"),
            args.ordinal("to_ordinal"),
            args.limit(0)
        ),
        nodes.nodes(expected)
    )

    private fun source(args: ParityArgs, expected: JsonElement): Outcome = Outcome(
        StorePlaceValues.source(store.source(ids.source(args.string("iri")))),
        records.source(expected),
        reworded = if (records.isReworded(expected)) 1 else 0
    )

    private fun location(args: ParityArgs, expected: JsonElement): Outcome = Outcome(
        store.location(args.node("iri"))?.let(StorePlaceValues::location),
        records.locationOrNull(expected)
    )

    private fun locationsByTag(args: ParityArgs, expected: JsonElement): Outcome = Outcome(
        StorePlaceValues.locations(
            store.locationsByTag(args.string("tag"), args.limit(GraphLimits.LOCATIONS))
        ),
        records.locations(expected)
    )

    private fun placeMatchLocations(args: ParityArgs, expected: JsonElement): Outcome = Outcome(
        StorePlaceValues.placeMatches(
            store.placeMatchLocations(args.node("place"), args.limit(GraphLimits.LOCATIONS))
        ),
        records.placeMatches(expected)
    )

    private fun locationSource(args: ParityArgs, expected: JsonElement): Outcome = Outcome(
        StorePlaceValues.source(store.locationSource(args.node("iri"))),
        records.source(expected),
        reworded = if (records.isReworded(expected)) 1 else 0
    )
}
