package io.github.gamug.evangeliza.domain.charlar

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Domain layer: asks a question in Buscar en detalle; the router calls it, and a test can fake it. */
fun interface DetalleAsking {
    suspend operator fun invoke(
        question: String,
        versionCode: String,
        onPhase: (DetallePhase) -> Unit
    ): DetalleOutcome
}

/**
 * Domain layer (FR-018, FR-049): Buscar en detalle with the provider the Reader chose. The question
 * is sent on one line. It runs on [io], as [QuestionReferences] requires, so onPhase is called off
 * the main thread.
 */
class AnswerInDetail(
    private val ask: AskInDetail,
    private val provider: SelectedProvider,
    private val io: CoroutineDispatcher
) : DetalleAsking {
    override suspend operator fun invoke(
        question: String,
        versionCode: String,
        onPhase: (DetallePhase) -> Unit
    ): DetalleOutcome = withContext(io) {
        ask(QuestionText.oneLine(question), versionCode, provider.forRun(), onPhase)
    }
}
