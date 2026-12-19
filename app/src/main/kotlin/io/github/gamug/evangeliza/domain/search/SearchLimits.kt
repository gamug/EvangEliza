package io.github.gamug.evangeliza.domain.search

/** Domain layer: how many results a search returns, as the user may set it (shared by Buscar and Buscar en detalle). */
object SearchLimits {
    const val DEFAULT = ExactSearchLimits.DEFAULT_LIMIT
    const val MIN = 5
    const val MAX = 30
    val RANGE = MIN..MAX
}
