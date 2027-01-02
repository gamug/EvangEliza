package io.github.gamug.evangeliza.data.graph

import io.github.gamug.evangeliza.domain.graph.GraphClaim
import io.github.gamug.evangeliza.domain.graph.GraphCounts
import io.github.gamug.evangeliza.domain.graph.GraphEdge
import io.github.gamug.evangeliza.domain.graph.GraphLabelMatch
import io.github.gamug.evangeliza.domain.graph.GraphLocation
import io.github.gamug.evangeliza.domain.graph.GraphNameMatch
import io.github.gamug.evangeliza.domain.graph.GraphOrdinals
import io.github.gamug.evangeliza.domain.graph.GraphPlaceMatches
import io.github.gamug.evangeliza.domain.graph.GraphSource
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/*
 * Both sides of a comparison are turned into the same plain values: Long for every integer, Double for every
 * real, String, Boolean, null, List and Map. The side of the store comes from the typed results; the side of the
 * records comes from P's JSON, with each IRI replaced by its id. The columns that the store does not keep are
 * left out of both sides: claim IRI, kind, marker, descent kind, and the name-match columns of a claim.
 */

/** The typed results of the store as plain values. */
internal object StoreValues {
    fun claims(claims: List<GraphClaim>): List<Any?> = claims.map(::claim)

    fun claim(claim: GraphClaim): Map<String, Any?> = mapOf(
        "id" to claim.id,
        "predicate" to claim.predicate.code.toLong(),
        "subject" to claim.subject,
        "object" to claim.obj,
        "passages" to claim.passages,
        "votes" to claim.votes?.toLong(),
        "score" to claim.score,
        "source" to claim.source
    )

    fun edges(edges: List<GraphEdge>): List<Any?> = edges.map {
        mapOf(
            "subject" to it.subject,
            "predicate" to it.predicate.code.toLong(),
            "object" to it.obj
        )
    }

    fun nameMatches(matches: List<GraphNameMatch>): List<Any?> = matches.map {
        mapOf(
            "subject" to it.subject,
            "target" to it.target,
            "method" to it.method,
            "ambiguous" to it.ambiguous,
            "candidate_count" to it.candidateCount.toLong(),
            "source" to it.source
        )
    }

    fun labelMatches(matches: List<GraphLabelMatch>): List<Any?> =
        matches.map { mapOf("node" to it.node, "label" to it.label, "kind" to it.kind) }

    fun ordinals(ordinals: GraphOrdinals?): Any? = ordinals?.let { listOf(it.from, it.to) }

    fun counts(counts: GraphCounts): Map<String, Any?> =
        mapOf("descriptions" to counts.descriptions, "locations" to counts.locations)
}

/** The typed results about sources, locations and places as plain values. */
internal object StorePlaceValues {
    fun source(source: GraphSource?): Any? = source?.let {
        mapOf(
            "source" to it.id,
            "iri" to it.iri,
            "name" to it.name,
            "licence" to it.licence,
            "attribution" to it.attribution,
            "url" to it.url
        )
    }

    fun location(location: GraphLocation): Map<String, Any?> = mapOf(
        "node" to location.node,
        "latitude" to location.latitude,
        "longitude" to location.longitude,
        "confidence" to location.confidence,
        "tipnr_tag" to location.tipnrTag
    )

    fun locations(locations: List<GraphLocation>): List<Any?> = locations.map(::location)

    fun placeMatches(found: GraphPlaceMatches): Map<String, Any?> = mapOf(
        "claims" to found.claims.toLong(),
        "locations" to locations(found.locations),
        "source" to found.source
    )
}

/** The records of P as plain values, in ids. */
internal class RecordValues(private val ids: ParityIds) {
    /** The claims that the graph keeps, in the order of P, and how many dropped ones were left out. */
    class Kept(val claims: List<Any?>, val dropped: Int)

    fun claims(result: JsonElement): Kept {
        val all = result.jsonArray.map { it.jsonObject }
        val kept = all.filter { ids.keepsClaim(it.text("iri")) }
        return Kept(kept.map(::claim), all.size - kept.size)
    }

    private fun claim(body: JsonObject): Map<String, Any?> = mapOf(
        "id" to ids.claim(body.text("iri")),
        "predicate" to ids.predicate(body.text("predicate")).code.toLong(),
        "subject" to ids.node(body.text("subject")),
        "object" to ids.node(body.text("object")),
        "passages" to nodes(body.getValue("passages")),
        "votes" to body.long("votes"),
        "score" to body.real("score"),
        "source" to ids.source(body.text("source"))
    )

    fun nodes(result: JsonElement): List<Long> = result.jsonArray.map {
        ids.node(it.jsonPrimitive.content)
    }

    fun edges(result: JsonElement): List<Any?> = result.jsonArray.map {
        val body = it.jsonObject
        mapOf(
            "subject" to ids.node(body.text("subject")),
            "predicate" to ids.predicate(body.text("predicate")).code.toLong(),
            "object" to ids.node(body.text("object"))
        )
    }

    fun nameMatches(result: JsonElement): List<Any?> = result.jsonArray.map {
        val body = it.jsonObject
        mapOf(
            "subject" to ids.node(body.text("subject")),
            "target" to ids.node(body.text("target")),
            "method" to body.text("method"),
            "ambiguous" to body.getValue("ambiguous").jsonPrimitive.booleanOrNull,
            "candidate_count" to body.long("candidate_count"),
            "source" to ids.source(body.text("source"))
        )
    }

    fun labelMatches(result: JsonElement): List<Any?> = result.jsonArray.map {
        val body = it.jsonObject
        mapOf(
            "node" to ids.node(body.text("iri")),
            "label" to body.text("label"),
            "kind" to body.text("kind")
        )
    }

    fun ordinals(result: JsonElement): Any? =
        if (result is JsonNull) null else (result as JsonArray).map { it.jsonPrimitive.longOrNull }

    fun counts(result: JsonElement): Map<String, Any?> = mapOf(
        "descriptions" to result.jsonObject.long("descriptions"),
        "locations" to result.jsonObject.long("locations")
    )

    fun text(result: JsonElement): String? =
        if (result is JsonNull) null else result.jsonPrimitive.content

    fun node(result: JsonElement): Long? =
        if (result is JsonNull) null else ids.node(result.jsonPrimitive.content)
}

/** The records about sources, locations and places as plain values, in ids. */
internal class RecordPlaceValues(private val ids: ParityIds) {
    private companion object {
        // `graph_export.schema.LICENCE_WORDS`: the exact words of the OpenBible page, approved in TASK-134.
        val APPROVED_WORDS =
            mapOf(
                "cross-references" to "Creative Commons Attribution License",
                "topic-scores" to "Creative Commons Attribution License"
            )
    }

    fun source(result: JsonElement): Any? = if (result is JsonNull) {
        null
    } else {
        val body = result.jsonObject
        mapOf(
            "source" to ids.source(body.text("iri")),
            "iri" to body.text("iri"),
            "name" to body.text("name"),
            "licence" to approvedLicence(body),
            "attribution" to body.text("attribution"),
            "url" to
                body.getValue("url").let {
                    if (it is JsonNull) null else it.jsonPrimitive.content
                }
        )
    }

    /** True when the licence words of P are replaced by the words approved in TASK-134 (adr-026, source). */
    fun isReworded(result: JsonElement): Boolean = result !is JsonNull &&
        approvedLicence(result.jsonObject) != result.jsonObject.text("licence")

    private fun approvedLicence(body: JsonObject): String {
        val key = body.text("iri").substringAfterLast('/')
        val licence = body.text("licence")
        return if (key in APPROVED_WORDS &&
            licence == "CC BY"
        ) {
            APPROVED_WORDS.getValue(key)
        } else {
            licence
        }
    }

    fun locationOrNull(result: JsonElement): Any? =
        if (result is JsonNull) null else location(result.jsonObject)

    fun locations(result: JsonElement): List<Any?> = result.jsonArray.map {
        location(it.jsonObject)
    }

    private fun location(body: JsonObject): Map<String, Any?> = mapOf(
        "node" to ids.node(body.text("iri")),
        "latitude" to body.real("latitude"),
        "longitude" to body.real("longitude"),
        "confidence" to body.real("confidence"),
        "tipnr_tag" to
            body.getValue("tipnr_tag").let {
                if (it is JsonNull) null else it.jsonPrimitive.content
            }
    )

    fun placeMatches(result: JsonElement): Map<String, Any?> {
        val body = result.jsonObject
        val source = body.getValue("source")
        return mapOf(
            "claims" to body.long("claims"),
            "locations" to locations(body.getValue("locations")),
            "source" to if (source is JsonNull) null else ids.source(source.jsonPrimitive.content)
        )
    }
}

internal fun JsonObject.text(name: String): String = getValue(name).jsonPrimitive.content

internal fun JsonObject.long(name: String): Long? = getValue(name).let {
    (it as? JsonPrimitive)?.longOrNull
}

internal fun JsonObject.real(name: String): Double? = getValue(name).let {
    (it as? JsonPrimitive)?.doubleOrNull
}
