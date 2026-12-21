package io.github.gamug.evangeliza.domain.search

/** Domain layer (FR-049): how much work a Charlar question asks for. */
enum class EffortMode {
    BUSCAR,
    BUSCAR_EN_DETALLE,
    PENSAMIENTO_PROFUNDO;

    /** False for the mode that arrives in a later version. */
    val selectable: Boolean get() = this != PENSAMIENTO_PROFUNDO
}
