package io.github.gamug.evangeliza.domain.search.semantic

import io.github.gamug.evangeliza.core.index.IndexRejection

/** Domain layer: where the meaning-search engine stands. */
sealed interface SearchEngineState {
    data object Idle : SearchEngineState

    data object Loading : SearchEngineState

    data class Ready(val engine: SemanticEngine) : SearchEngineState

    /** [rejection] is set only when [reason] is [UnavailableReason.INDEX_REJECTED]. */
    data class Unavailable(val reason: UnavailableReason, val rejection: IndexRejection? = null) :
        SearchEngineState
}
