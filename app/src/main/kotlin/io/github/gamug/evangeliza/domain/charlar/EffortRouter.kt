package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.provider.ChatAnswer
import io.github.gamug.evangeliza.domain.reading.ReadingRepository
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import io.github.gamug.evangeliza.domain.search.BuscarResult
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.domain.search.SearchBuscar
import io.github.gamug.evangeliza.domain.warn

private const val TAG = "EffortRouter"

/** Domain layer: what a mode answers for a query. */
sealed interface EffortAnswer {
    data class Buscar(val result: BuscarResult) : EffortAnswer

    /**
     * A checked answer of Buscar en detalle, with the version it was written for and its book names. [raw] is the
     * answer as the provider wrote it, which is what a saved chat keeps (adr-025).
     */
    data class Detalle(
        val version: VersionInfo,
        val answer: CheckedAnswer,
        val books: Map<Int, String>,
        val raw: ChatAnswer
    ) : EffortAnswer

    /** No verse was found for the question; nothing was sent for the answer. */
    data object NoVerses : EffortAnswer

    /** The run failed with [code]. */
    data class Failed(val code: ErrorCode) : EffortAnswer

    /** The local search cannot run, or the mode is not built yet (Pensamiento profundo); nothing was sent. */
    data class Unavailable(val mode: EffortMode) : EffortAnswer
}

/** Domain layer: sends a query to the mode the user chose; [onPhase] hears the steps of Buscar en detalle. */
fun interface EffortRouting {
    suspend fun route(
        mode: EffortMode,
        query: String,
        version: VersionInfo,
        onPhase: (DetallePhase) -> Unit
    ): EffortAnswer

    /** Tries to fix a local search that cannot run, before the question is asked again. Sends nothing. */
    suspend fun repairSearch(versionCode: String) = Unit
}

/**
 * Domain layer (FR-049): Buscar runs on the device. Buscar en detalle runs through [answerInDetail]; without it, and
 * for Pensamiento profundo, the answer is [EffortAnswer.Unavailable] and nothing is read, searched or sent. The book
 * names are read before anything is sent, so a failed read sends nothing.
 */
class EffortRouter(
    private val buscar: SearchBuscar,
    private val reading: ReadingRepository,
    private val logger: AppLogger,
    private val answerInDetail: DetalleAsking? = null,
    private val repair: suspend (String) -> Unit = {}
) : EffortRouting {
    override suspend fun repairSearch(versionCode: String) = repair(versionCode)

    override suspend fun route(
        mode: EffortMode,
        query: String,
        version: VersionInfo,
        onPhase: (DetallePhase) -> Unit
    ): EffortAnswer = when {
        mode == EffortMode.BUSCAR -> EffortAnswer.Buscar(buscar(query, version))

        mode == EffortMode.BUSCAR_EN_DETALLE && answerInDetail != null ->
            detail(answerInDetail, query, version, onPhase)

        else -> EffortAnswer.Unavailable(mode)
    }

    private suspend fun detail(
        asking: DetalleAsking,
        query: String,
        version: VersionInfo,
        onPhase: (DetallePhase) -> Unit
    ): EffortAnswer {
        val books = try {
            reading.books(version.code).associate { it.number to it.name }
        } catch (e: DomainException) {
            logger.warn(TAG, "could not read the book names", mapOf("code" to e.code.name))
            return EffortAnswer.Failed(ErrorCode.STORAGE)
        }
        return when (val outcome = asking(query, version.code, onPhase)) {
            is DetalleOutcome.Answered -> checked(outcome, version, books)

            is DetalleOutcome.NoVerses -> EffortAnswer.NoVerses

            is DetalleOutcome.SearchUnavailable ->
                EffortAnswer.Unavailable(EffortMode.BUSCAR_EN_DETALLE)

            is DetalleOutcome.Failed -> EffortAnswer.Failed(outcome.code)
        }
    }

    private fun checked(
        outcome: DetalleOutcome.Answered,
        version: VersionInfo,
        books: Map<Int, String>
    ): EffortAnswer {
        val answer = CheckCitations(outcome.answer, outcome.sent)
        return if (answer.sections.isEmpty()) {
            logger.warn(TAG, "the answer had no text left", mapOf("dropped" to answer.dropped))
            EffortAnswer.Failed(ErrorCode.UNKNOWN)
        } else {
            EffortAnswer.Detalle(version, answer, books, outcome.answer)
        }
    }
}
