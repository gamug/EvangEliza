package io.github.gamug.evangeliza.domain.search.semantic

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.warn
import kotlinx.coroutines.CancellationException

private const val TAG = "SemanticSearch"

/** Domain layer: turns load failures into states and log lines that hold no query, verse or path. */
internal class LoadReporter(private val logger: AppLogger) {
    fun unavailable(failure: LoadOutcome.Failed): SearchEngineState {
        logger.warn(
            TAG,
            "semantic search unavailable",
            mapOf("reason" to failure.reason.name, "rejection" to failure.rejection?.name)
        )
        return SearchEngineState.Unavailable(failure.reason, failure.rejection)
    }

    // A loader that throws is a bug, but the app must go on without meaning search.
    suspend fun <T> guarded(block: suspend () -> LoadOutcome<T>): LoadOutcome<T> {
        val result = runCatching { block() }
        result.exceptionOrNull()?.let { error ->
            if (error is CancellationException) throw error
            logger.warn(TAG, "loader failed", mapOf("error" to error::class.simpleName))
            return LoadOutcome.Failed(UnavailableReason.UNKNOWN)
        }
        return result.getOrThrow()
    }
}
