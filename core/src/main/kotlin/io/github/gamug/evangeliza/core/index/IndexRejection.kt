package io.github.gamug.evangeliza.core.index

/** Why a reader refused an index file (adr-019). Each rejection carries exactly one reason. */
enum class IndexRejection {
    TRUNCATED,
    BAD_MAGIC,
    UNSUPPORTED_VERSION,
    BAD_HEADER,
    SIZE_MISMATCH,
    PAYLOAD_HASH_MISMATCH,
    MODEL_MISMATCH,
    PREPROCESSING_MISMATCH,
    DIMENSION_MISMATCH,
    BIBLE_VERSION_MISMATCH,
    BAD_VERSE_IDS,
    BAD_SCALES
}

/** Raised for every refused index; [detail] never contains verse text. */
class IndexRejectedException(val reason: IndexRejection, val detail: String) :
    Exception("index rejected ($reason): $detail")

internal fun reject(reason: IndexRejection, detail: String): Nothing =
    throw IndexRejectedException(reason, detail)
