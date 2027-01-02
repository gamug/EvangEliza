package io.github.gamug.evangeliza.domain.graph

/** The limits of P's queries: the default of each one and the largest value that it accepts. */
object GraphLimits {
    const val CLAIMS_FROM = 500
    const val CLAIMS_TO_NODE = 50
    const val CLAIMS_TO_PASSAGE = 20
    const val CLAIMS_MAXIMUM = 50
    const val LABELS = 10
    const val LABELS_MAXIMUM = 50
    const val LOCATIONS = 3
    const val LOCATIONS_MAXIMUM = 10
}

/**
 * The read-only graph of `Pensamiento profundo` (adr-026): the 20 queries of P's `GraphStore`, with the same rows
 * in the same order. Names are those of P in camel case, and a node, passage, claim or source is an id that is
 * valid only inside one release of the graph. No query uses the network or writes anything.
 *
 * The order of the rows is part of the contract. Where P orders by IRI the store orders by id, because ids are
 * ranked by the UTF-8 bytes of the IRI (adr-026, point 2). A limit that P clamps is clamped here in the same way.
 *
 * Name-match claims are not in this store. In P a bridge by name (a claim of kind NameMatch or PlaceMatch, with no
 * predicate) carries the passages that back it. The graph keeps `name_match` rows and `place_match` rows without
 * those passages, so that backing is lost, and `claims_for` with `predicate=None` has no typed equivalent
 * ([GraphClaimQueries.claimsFor] takes a predicate). Use [GraphNodeQueries.nameMatches] for the bridges.
 *
 * Dropped columns and the results that P cuts at 4,000 characters (TASK-136). The cut is `MAX_RESULT_CHARS` of
 * P's `navigator_tools.py` (commit 0ed5fbb). Its tools read only these fields of a claim: predicate, subject,
 * object, score, votes, source, passages, and the claim IRI as the last sort key of `node_passages`. They read
 * `ambiguous`, `method` and `candidate_count` only from a name match, which has its own table here. Nothing in
 * that file reads `marker`, `descent_kind` or the `kind` of a claim, and the claim IRI cannot change a result
 * because the id of a claim has the order of its IRI. So no dropped column changes a result that P cuts.
 * Checked on 2027-01-02 with: `grep -n "marker\|descent_kind\|\.kind\|c\.iri" navigator_tools.py`.
 * The dropped claims and edges themselves (the sibling, partner and see-also claims, the wrong references of
 * Nave's, and the `crossReference` edges) are absent from the results of this store; the parity test lists them.
 */
interface GraphStore :
    GraphClaimQueries,
    GraphNodeQueries,
    GraphPlaceQueries,
    AutoCloseable

/** The claims. Every claim comes with the passages that back it, in ascending id order. */
interface GraphClaimQueries {
    /** The claims of this subject, predicate and object, by id. */
    fun claimsFor(subject: Long, predicate: GraphPredicate, obj: Long): List<GraphClaim>

    /**
     * The claims of this subject with one of the predicates, by predicate, object, id. P does not clamp this
     * limit: 0 gives no claim and a negative limit gives all of them.
     */
    fun claimsFrom(
        subject: Long,
        predicates: Collection<GraphPredicate>,
        limit: Int = GraphLimits.CLAIMS_FROM
    ): List<GraphClaim>

    /** The claims whose object is this node, by predicate, subject, id; the limit is clamped to 1..50. */
    fun claimsToNode(
        obj: Long,
        predicates: Collection<GraphPredicate>,
        limit: Int = GraphLimits.CLAIMS_TO_NODE
    ): List<GraphClaim>

    /** The passages that back this claim, by id. */
    fun claimBacking(claim: Long): List<Long>

    /**
     * The claims backed by a passage that overlaps [from]..[to]: the best score first, then the votes, a claim
     * with none last, then by id. An empty or null [predicates] means all. The limit is clamped to 1..50, and a
     * range that is reversed gives nothing.
     */
    fun claimsToRange(
        from: Long,
        to: Long,
        predicates: Collection<GraphPredicate>? = null,
        limit: Int = GraphLimits.CLAIMS_TO_PASSAGE
    ): List<GraphClaim>

    /**
     * The claims whose object is a passage that overlaps [from]..[to] (wholly inside it when [inside]), ordered
     * as [claimsToRange]; the same limit and the same tolerance.
     */
    fun claimsToObject(
        from: Long,
        to: Long,
        predicates: Collection<GraphPredicate>? = null,
        limit: Int = GraphLimits.CLAIMS_TO_PASSAGE,
        inside: Boolean = false
    ): List<GraphClaim>
}

/** The nodes: links, names, labels and descriptions. */
interface GraphNodeQueries {
    /** The ten predicates that P's walk may chain, by code: [GraphPredicate.chainable]. */
    fun chainable(): List<GraphPredicate>

    /** The links from this node with one of the predicates, by predicate, object. */
    fun neighbours(node: Long, predicates: Collection<GraphPredicate>): List<GraphEdge>

    /** The name matches that have this node as subject or as target, by subject, target, method. */
    fun nameMatches(node: Long): List<GraphNameMatch>

    /**
     * The nodes whose label holds the text, ignoring case and accents: exact, then prefix, then contains, then
     * the shorter label first, then by id. [kinds] keeps the nodes of exactly those kinds (case-sensitive) when
     * it is not empty. The limit is clamped to 1..50. The text is bound as a parameter and its wildcards are
     * literal.
     *
     * Two assumptions, both set by the exporter: the `folded` column of a label is P's fold of its text, and a
     * node of kind `term` (an ontology term, IRI without `/id/`) has the kind `other`, as P's `find_labels`
     * gives it.
     */
    fun findLabels(
        text: String,
        kinds: Collection<String>? = null,
        limit: Int = GraphLimits.LABELS
    ): List<GraphLabelMatch>

    /** The first label of the node (the one of the first source), or null. */
    fun label(node: Long): String?

    /** The node that a description describes, or null. The description text is not stored. */
    fun describedNode(description: Long): Long?

    /** The numbers of locations and of description links. */
    fun counts(): GraphCounts
}

/** The passages, the sources and the places. */
interface GraphPlaceQueries {
    /** The first and the last ordinal of a passage, or null. */
    fun passageRange(passage: Long): GraphOrdinals?

    /**
     * The passages that overlap [from]..[to], by first ordinal, last ordinal, id. P does not clamp this limit:
     * 0 gives nothing and a negative limit gives all of them.
     */
    fun passagesIn(from: Long, to: Long, limit: Int): List<Long>

    /** The credits of a source, or null. */
    fun source(source: Long): GraphSource?

    /** The coordinates of a location node, or null. */
    fun location(node: Long): GraphLocation?

    /** The locations with this TIPNR tag, the most confident first (none last), then by id; limit 1..10. */
    fun locationsByTag(tag: String, limit: Int = GraphLimits.LOCATIONS): List<GraphLocation>

    /** The geocoded locations that the place-match claims name for this TIPNR place; limit 1..10. */
    fun placeMatchLocations(place: Long, limit: Int = GraphLimits.LOCATIONS): GraphPlaceMatches

    /** The credits of the source of this location, or null. */
    fun locationSource(node: Long): GraphSource?
}
