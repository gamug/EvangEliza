package io.github.gamug.evangeliza.domain.search.semantic

import kotlinx.coroutines.flow.StateFlow

/** Domain layer: owns the meaning-search engine for the app's life. Nothing here throws. */
interface SemanticSearch {
    val state: StateFlow<SearchEngineState>

    /** Starts loading for the active version; later calls do nothing. */
    fun start()

    /**
     * Reinstalls the files and loads again for [versionCode], only after an [SearchEngineState.Unavailable] that a
     * repair can fix; otherwise does nothing. Returns when it ends, so a following [awaitEngine] sees the result.
     */
    suspend fun repair(versionCode: String)

    /** The engine for [versionCode], loading its index if needed: [SearchEngineState.Ready] or Unavailable. */
    suspend fun awaitEngine(versionCode: String): SearchEngineState
}
