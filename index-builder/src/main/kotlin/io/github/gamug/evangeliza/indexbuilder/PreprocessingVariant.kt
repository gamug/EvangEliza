package io.github.gamug.evangeliza.indexbuilder

/** How the text of one verse is turned into a passage input (TASK-091, experimental). */
enum class PassageFormat(val id: String, val description: String) {
    RAW("raw", "passage: + verse text"),
    QUERY_PREFIXED("query-prefixed", "query: + verse text"),
    NORMALIZED("normalized", "passage: + normalized verse text"),
    REFERENCE("reference", "passage: + book chapter:verse. + verse text"),
    CONTEXT_1("context-1", "passage: + previous, verse, next (same chapter)"),
    CONTEXT_2("context-2", "passage: + 2 before, verse, 2 after (same chapter)")
}

/** How a query is turned into an input (TASK-091, experimental). */
enum class QueryFormat(val description: String) {
    QUERY_PREFIX("query: + trimmed query"),
    PASSAGE_PREFIX("passage: + trimmed query"),
    NORMALIZED("query: + normalized query")
}

/** How the query vector is compared with the passage vectors. */
enum class VectorScoring(val description: String) {
    INT8("int8 cosine scan, as the app"),
    FLOAT("float cosine scan")
}

/** A named recipe: passage format, query format and scoring. [V1] is the production recipe (adr-019). */
enum class PreprocessingVariant(
    val id: String,
    val passage: PassageFormat,
    val query: QueryFormat,
    val scoring: VectorScoring
) {
    V1("v1", PassageFormat.RAW, QueryFormat.QUERY_PREFIX, VectorScoring.INT8),
    V1_FLOAT("v1-float", PassageFormat.RAW, QueryFormat.QUERY_PREFIX, VectorScoring.FLOAT),
    QUERY_AS_PASSAGE(
        "query-as-passage",
        PassageFormat.RAW,
        QueryFormat.PASSAGE_PREFIX,
        VectorScoring.INT8
    ),
    BOTH_QUERY(
        "both-query",
        PassageFormat.QUERY_PREFIXED,
        QueryFormat.QUERY_PREFIX,
        VectorScoring.INT8
    ),
    NORMALIZED_TEXT(
        "normalized",
        PassageFormat.NORMALIZED,
        QueryFormat.NORMALIZED,
        VectorScoring.INT8
    ),
    CONTEXT_ONE(
        "context-1",
        PassageFormat.CONTEXT_1,
        QueryFormat.QUERY_PREFIX,
        VectorScoring.INT8
    ),
    REFERENCE_PREFIX(
        "reference",
        PassageFormat.REFERENCE,
        QueryFormat.QUERY_PREFIX,
        VectorScoring.INT8
    ),
    CONTEXT_TWO(
        "context-2",
        PassageFormat.CONTEXT_2,
        QueryFormat.QUERY_PREFIX,
        VectorScoring.INT8
    );

    companion object {
        /** The variants a run compares when none are named. */
        val DEFAULT_EXPERIMENT_VARIANTS: List<PreprocessingVariant> = entries.take(DEFAULT_COUNT)

        /** Throws [IllegalArgumentException] for an unknown id. */
        fun fromId(id: String): PreprocessingVariant =
            requireNotNull(entries.firstOrNull { it.id == id }) {
                "unknown variant $id; known: ${entries.joinToString(", ") { it.id }}"
            }

        private const val DEFAULT_COUNT = 6
    }
}
