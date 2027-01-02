package io.github.gamug.evangeliza.domain.graph

/**
 * The predicates of `graph.sqlite` schema 1.0 with their fixed codes, in the order of their names (adr-026,
 * point 2), so that ordering by code equals P's ordering by predicate IRI.
 */
enum class GraphPredicate {
    AlignsTo,
    AncestorOf,
    ChildOf,
    CrossReference,
    DescendantOf,
    HasForm,
    HasLocation,
    HasSubtopic,
    MemberOfTribe,
    OccursIn,
    ParentOf,
    ParentTopic,
    PartnerOf,
    RelevantTo,
    SeeAlso,
    SiblingOf,
    TopicPassage;

    /** The code of the predicate in the file: its position in the list, counted from 1. */
    val code: Int get() = ordinal + 1

    companion object {
        /**
         * The predicates that P's walk may chain: the ten that its ontology marks `bo:chainable true`
         * (P `graph_store.py` `read_chainable`, `ontology/edges.ttl`, `ontology/topics.ttl`), by code. The
         * list is fixed here because schema 1.0 does not store it. The graph does not keep the
         * `crossReference` edges, nor the claims of `siblingOf`, `partnerOf` and `seeAlso` (their edges stay),
         * but they stay in the list because P lists them.
         */
        val chainable: List<GraphPredicate> =
            listOf(
                AncestorOf,
                ChildOf,
                CrossReference,
                DescendantOf,
                HasSubtopic,
                ParentOf,
                ParentTopic,
                PartnerOf,
                SeeAlso,
                SiblingOf
            )

        /** The predicate with this code, or null when the code is not one of schema 1.0. */
        fun fromCode(code: Int): GraphPredicate? = entries.getOrNull(code - 1)
    }
}

/** A direct link between two nodes. Ids are valid only inside one release of the graph (adr-026). */
data class GraphEdge(val subject: Long, val predicate: GraphPredicate, val obj: Long)

/**
 * A claim of a source. [id] is the rank of the claim IRI among the kept claims, so sorting by id equals sorting
 * by P's claim IRI. The IRI, marker, descent kind, kind and name-match columns of P are not stored.
 */
data class GraphClaim(
    val id: Long,
    val predicate: GraphPredicate,
    val subject: Long,
    val obj: Long,
    val passages: List<Long>,
    val votes: Int?,
    val score: Double?,
    val source: Long
)

/** A name match: a TIPNR name and a Nave's topic that the rules matched. */
data class GraphNameMatch(
    val subject: Long,
    val target: Long,
    val method: String,
    val ambiguous: Boolean,
    val candidateCount: Int,
    val source: Long
)

/** A node found by a label. [kind] is the kind of P: the part of the IRI after `/id/`, or `other`. */
data class GraphLabelMatch(val node: Long, val label: String, val kind: String)

/** The first and the last ordinal of a passage: `book x 1000000 + chapter x 1000 + verse`. */
data class GraphOrdinals(val from: Long, val to: Long)

/** The credits of a source. */
data class GraphSource(
    val id: Long,
    val iri: String,
    val name: String,
    val licence: String,
    val attribution: String,
    val url: String?
)

/** The coordinates of a location node. */
data class GraphLocation(
    val node: Long,
    val latitude: Double,
    val longitude: Double,
    val confidence: Double?,
    val tipnrTag: String?
)

/** The geocoded locations that the place-match claims name for a TIPNR place (at most 5 claims were read). */
data class GraphPlaceMatches(val claims: Int, val locations: List<GraphLocation>, val source: Long?)

/** Counts only. */
data class GraphCounts(val locations: Long, val descriptions: Long)
