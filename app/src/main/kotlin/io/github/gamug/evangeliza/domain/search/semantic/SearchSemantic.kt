package io.github.gamug.evangeliza.domain.search.semantic

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.index.IndexRejection
import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.reading.ReadingRepository
import io.github.gamug.evangeliza.domain.settings.SearchPreferences
import io.github.gamug.evangeliza.domain.warn
import kotlin.coroutines.cancellation.CancellationException

private const val TAG = "SearchSemantic"

/** Domain layer: a verse found by meaning; [score] only orders the matches and is never shown (WI-039). */
data class SemanticMatch(
    val versionCode: String,
    val id: VerseId,
    val text: String,
    val score: Float
)

/** Domain layer: the outcome of a meaning search. */
sealed interface SemanticSearchResult {
    data class Found(val matches: List<SemanticMatch>) : SemanticSearchResult

    data class Unavailable(val reason: UnavailableReason, val rejection: IndexRejection?) :
        SemanticSearchResult

    data class Failed(val code: ErrorCode) : SemanticSearchResult
}

/** Domain layer (FR-013): the verses of one version closest in meaning to a query. Never throws. */
class SearchSemantic(
    private val search: SemanticSearch,
    private val reading: ReadingRepository,
    private val preferences: SearchPreferences,
    private val logger: AppLogger
) {
    /** [limit] defaults to the user's maximum of results. */
    suspend operator fun invoke(
        query: String,
        versionCode: String,
        limit: Int? = null
    ): SemanticSearchResult {
        if (query.isBlank()) return SemanticSearchResult.Found(emptyList())
        return try {
            when (val state = search.awaitEngine(versionCode)) {
                is SearchEngineState.Ready -> find(state.engine, query, limit)

                is SearchEngineState.Unavailable ->
                    SemanticSearchResult.Unavailable(state.reason, state.rejection)

                else -> SemanticSearchResult.Failed(ErrorCode.UNKNOWN)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: DomainException) {
            logger.warn(TAG, "meaning search failed", mapOf("code" to e.code.name), e)
            SemanticSearchResult.Failed(e.code)
        } catch (expectedFailure: Exception) {
            // Any engine failure (the runtime throws its own types) becomes a result; only the class is logged.
            logger.warn(
                TAG,
                "meaning search failed",
                mapOf("error" to expectedFailure.javaClass.simpleName)
            )
            SemanticSearchResult.Failed(ErrorCode.UNKNOWN)
        }
    }

    private suspend fun find(
        engine: SemanticEngine,
        query: String,
        limit: Int?
    ): SemanticSearchResult {
        val hits = engine.search(query, limit ?: preferences.maxResults())
        val texts = reading.verseTexts(engine.versionCode, hits.map { it.id })
        val matches = hits.mapNotNull { hit ->
            texts[hit.id]?.let { SemanticMatch(engine.versionCode, hit.id, it, hit.score) }
        }
        if (matches.size < hits.size) {
            logger.warn(
                TAG,
                "verses missing from the version",
                mapOf("count" to hits.size - matches.size)
            )
        }
        return SemanticSearchResult.Found(matches)
    }
}
