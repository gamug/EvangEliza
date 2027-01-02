package io.github.gamug.evangeliza.domain.graph

/**
 * Why `graph.sqlite` is rejected when it is opened: exactly one reason, found by checks that run in this order
 * (adr-026, point 1).
 */
enum class GraphRejection {
    /** The file is missing, is not SQLite, or gives an SQLite error while these checks run. */
    CANNOT_OPEN,

    /** `schema_version` is missing, is not `major.minor`, or has a major other than 1. */
    UNSUPPORTED_SCHEMA,

    /** Another required key of `meta` is missing or empty. */
    MISSING_META,

    /** `release` is not the name of the folder that holds the file. */
    RELEASE_MISMATCH,

    /** A table of schema 1.0 is missing. */
    MISSING_TABLE
}

/** The file was rejected for [reason]. The message holds the reason and never a value read from the file. */
class GraphRejectedException(val reason: GraphRejection, cause: Throwable? = null) :
    Exception(reason.name, cause)
