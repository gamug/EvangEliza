package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.ranking.ReciprocalRankFusion
import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.info
import io.github.gamug.evangeliza.domain.provider.ChatAnswer
import io.github.gamug.evangeliza.domain.provider.ChatRequest
import io.github.gamug.evangeliza.domain.warn
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "AskInDetail"
private const val NANOS_PER_MILLI = 1_000_000L

/** Domain layer: asks one provider; the provider and the key are already chosen, so the pipeline never sees a key. */
fun interface AskProvider {
    suspend operator fun invoke(request: ChatRequest): ChatAnswer
}

/** The step of a Buscar en detalle run the screen shows. */
enum class DetallePhase { EXPANDING, SEARCHING, WRITING }

/** Domain layer: how a Buscar en detalle run ended. */
sealed interface DetalleOutcome {
    /** [answer] is the synthesis answer, as the provider gave it; [sent] are the only verses it may cite. */
    data class Answered(val answer: ChatAnswer, val sent: SentVerses) : DetalleOutcome

    /** No verse was found and none was named, or the question is blank: nothing was sent for synthesis. */
    data object NoVerses : DetalleOutcome

    /** The local search cannot run, so nothing was sent to the provider. */
    data object SearchUnavailable : DetalleOutcome

    /** A provider call failed, or the 60 s run limit passed before the synthesis could start or finish. */
    data class Failed(val code: ErrorCode) : DetalleOutcome
}

/**
 * Domain layer (WI-029, FR-049): Buscar en detalle. The question is searched locally first ([RetrieveVerses]); then up
 * to [RetrievalLimits.MAX_ROUNDS] rounds ask the provider for at most [RetrievalLimits.MAX_QUERIES_PER_ROUND] expanded
 * queries each and search them locally. Round 1 always runs; rounds 2 and 3 run only while fewer than
 * [RetrievalLimits.ENOUGH_PASSAGES] different verses were found and [RetrievalLimits.ROUNDS_DEADLINE] has not passed.
 * A round (provider call and local searches) cut off by that deadline is dropped. The rankings of the question and of
 * every completed query are merged ([ReciprocalRankFusion.merge], at most [RetrievalLimits.MAX_PASSAGES]), the
 * verses named in the question are added, and exactly one synthesis request is sent with what is left of
 * [RetrievalLimits.RUN_LIMIT]. At most 3 expansion calls and 1 synthesis call are made.
 *
 * The 60 s clock starts after the first local search (the model load is not counted). With no verse found and none
 * named no synthesis request is made. A [DomainException] of the provider ends the run with its code, with no retry;
 * cancellation is always rethrown. A blank question gives [DetalleOutcome.NoVerses] before any search or call.
 * Only counts, codes and milliseconds are logged, never the question, a query, a verse, the answer or a key.
 *
 * [now] is a clock in milliseconds that only moves forward; the default is the monotonic system clock.
 */
class AskInDetail(
    private val retrieve: RetrieveVerses,
    private val build: BuildPassages,
    private val references: QuestionReferences,
    private val logger: AppLogger,
    private val now: () -> Long = { System.nanoTime() / NANOS_PER_MILLI }
) {
    suspend operator fun invoke(
        question: String,
        versionCode: String,
        ask: AskProvider,
        onPhase: (DetallePhase) -> Unit
    ): DetalleOutcome {
        if (question.isBlank()) return DetalleOutcome.NoVerses
        onPhase(DetallePhase.EXPANDING)
        val own = retrieve(question, versionCode)
        return if (own is QueryVerses.Found) {
            Run(question, versionCode, ask, onPhase).execute(own.ids)
        } else {
            logger.info(TAG, "local search unavailable")
            DetalleOutcome.SearchUnavailable
        }
    }

    private class Round(val queries: List<String>, val rankings: List<List<VerseId>>)

    /** One run: its inputs and what the completed rounds found so far. */
    private inner class Run(
        private val question: String,
        private val versionCode: String,
        private val ask: AskProvider,
        private val onPhase: (DetallePhase) -> Unit
    ) {
        private val rankings = mutableListOf<List<VerseId>>()
        private val used = mutableListOf(question)
        private var rounds = 0
        private var start = 0L

        suspend fun execute(own: List<VerseId>): DetalleOutcome {
            start = now()
            rankings.add(own)
            return try {
                gather()
                finish()
            } catch (e: DomainException) {
                val fields = mapOf("code" to e.code.name, "ms" to elapsed())
                logger.warn(TAG, "provider call failed", fields)
                DetalleOutcome.Failed(e.code)
            }
        }

        private fun elapsed() = now() - start

        private fun deadlineLeft() = RetrievalLimits.ROUNDS_DEADLINE.inWholeMilliseconds - elapsed()

        private fun wanted(round: Int): Boolean {
            val found = rankings.flatten().toSet().size
            return round == 1 || (found < RetrievalLimits.ENOUGH_PASSAGES && deadlineLeft() > 0)
        }

        private suspend fun gather() {
            var round = 1
            var cut = false
            while (!cut && round <= RetrievalLimits.MAX_ROUNDS && wanted(round)) {
                if (round > 1) onPhase(DetallePhase.EXPANDING)
                // A TimeoutCancellationException thrown by the provider would propagate as cancellation.
                val result = withTimeoutOrNull(maxOf(deadlineLeft(), 0L)) { runRound(round > 1) }
                if (result == null) {
                    // A timeout that wins a race with the caller's cancellation must not hide it.
                    currentCoroutineContext().ensureActive()
                    logger.info(TAG, "round cut off", mapOf("round" to round))
                    cut = true
                } else {
                    used.addAll(result.queries)
                    rankings.addAll(result.rankings)
                    rounds++
                }
                round++
            }
        }

        private suspend fun runRound(again: Boolean): Round {
            val answer = ask(CharlarRequests.expansion(question, again))
            val queries = ExpandedQueries.parse(answer.text, used)
            onPhase(DetallePhase.SEARCHING)
            val found = queries.mapNotNull {
                (retrieve(it, versionCode) as? QueryVerses.Found)?.ids
            }
            val fields = mapOf("queries" to queries.size, "searched" to found.size)
            logger.info(TAG, "round done", fields)
            return Round(queries, found)
        }

        private suspend fun finish(): DetalleOutcome {
            val ranked = ReciprocalRankFusion.merge(rankings, RetrievalLimits.MAX_PASSAGES)
            val named = references(question, versionCode)
            if (ranked.isEmpty() && named.isEmpty()) return noVerses()
            onPhase(DetallePhase.WRITING)
            val sent = build(versionCode, ranked, named)
            return if (sent.verses.isEmpty()) noVerses() else synthesize(sent)
        }

        private suspend fun synthesize(sent: SentVerses): DetalleOutcome {
            val remaining = RetrievalLimits.RUN_LIMIT.inWholeMilliseconds - elapsed()
            val answer = if (remaining > 0) {
                withTimeoutOrNull(remaining) { ask(CharlarRequests.synthesis(question, sent)) }
            } else {
                null
            }
            if (answer == null) currentCoroutineContext().ensureActive()
            return if (answer == null) {
                val fields = mapOf("rounds" to rounds, "ms" to elapsed())
                logger.warn(TAG, "run limit passed", fields)
                DetalleOutcome.Failed(ErrorCode.TIMEOUT)
            } else {
                val fields = mapOf(
                    "rounds" to rounds,
                    "sent" to sent.verses.size,
                    "ms" to elapsed()
                )
                logger.info(TAG, "answered", fields)
                DetalleOutcome.Answered(answer, sent)
            }
        }

        private fun noVerses(): DetalleOutcome {
            logger.info(TAG, "no verses", mapOf("rounds" to rounds, "ms" to elapsed()))
            return DetalleOutcome.NoVerses
        }
    }
}
