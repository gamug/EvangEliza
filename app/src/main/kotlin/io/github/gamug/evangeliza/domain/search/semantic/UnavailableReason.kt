package io.github.gamug.evangeliza.domain.search.semantic

/** Domain layer: why meaning search cannot run. Reading and Buscar never depend on it (AC-FR017-01). */
enum class UnavailableReason {
    MODEL_MISSING,
    MODEL_DAMAGED,
    TOKENIZER_DAMAGED,
    INDEX_MISSING,
    INDEX_NOT_INSTALLED,
    INDEX_REJECTED,
    STORAGE_FULL,
    UNKNOWN
}
