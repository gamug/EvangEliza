package io.github.gamug.evangeliza.domain.search.semantic

import kotlinx.coroutines.flow.StateFlow

/** Domain layer: owns the meaning-search engine for the app's life. Nothing here throws. */
interface SemanticSearch {
    val state: StateFlow<SearchEngineState>

    /** Starts loading for the active version; later calls do nothing. */
    fun start()

    /** Loads again and reinstalls the files, after an [SearchEngineState.Unavailable]. */
    fun retry()

    /** The engine for [versionCode], loading its index if needed: [SearchEngineState.Ready] or Unavailable. */
    suspend fun awaitEngine(versionCode: String): SearchEngineState
}
