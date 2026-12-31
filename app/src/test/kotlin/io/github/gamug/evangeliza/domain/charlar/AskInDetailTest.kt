package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.provider.ChatAnswer
import io.github.gamug.evangeliza.domain.provider.ChatRequest
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.ReadingRepository
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.search.ExactTextRepository
import io.github.gamug.evangeliza.domain.search.ResolveReference
import io.github.gamug.evangeliza.domain.search.SearchExactText
import io.github.gamug.evangeliza.domain.search.semantic.SearchEngineState
import io.github.gamug.evangeliza.domain.search.semantic.SearchSemantic
import io.github.gamug.evangeliza.domain.search.semantic.SemanticSearch
import io.github.gamug.evangeliza.domain.search.semantic.UnavailableReason
import io.github.gamug.evangeliza.domain.settings.SearchPreferences
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.RecordingAppLogger
import io.github.gamug.evangeliza.testing.VERSE_MARKER
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

private const val VERSION = "rvg_2004"
private const val QUESTION = "que es la fe"
private const val SECOND = 1000L

private fun id(chapter: Int, verse: Int) = VerseId(1, chapter, verse)

private fun ids(chapter: Int, range: IntRange) = range.map { id(chapter, it) }

private fun line(chapter: Int, verse: Int) = "[v:1-$chapter-$verse] $VERSE_MARKER $verse"

private fun lines(chapter: Int, range: IntRange) = range.joinToString("\n") { line(chapter, it) }

private fun synthesisOf(question: String, block: String) = ChatRequest(
    CharlarInstructions.analisisBiblico,
    "Pregunta:\n$question\n\nVersículos:\n$block"
)

private fun isSynthesis(request: ChatRequest) =
    request.instructions == CharlarInstructions.analisisBiblico

/** Test helper: the semantic search is never installed or is broken, so queries run on exact words alone. */
private class NoVectors(var reason: UnavailableReason) : SemanticSearch {
    override val state: StateFlow<SearchEngineState> = MutableStateFlow(SearchEngineState.Idle)

    override fun start() = Unit

    override suspend fun repair(versionCode: String) = Unit

    override suspend fun awaitEngine(versionCode: String): SearchEngineState =
        SearchEngineState.Unavailable(reason)
}

/** Test helper: the exact-text store; the verses of a query are those set for its normalised words. */
private class Store : ExactTextRepository {
    val byWords = mutableMapOf<String, List<VerseId>>()
    val delays = mutableMapOf<String, Long>()
    val failing = mutableSetOf<String>()
    val searched = mutableListOf<String>()

    override suspend fun findVerses(
        versionCode: String,
        words: List<String>,
        limit: Int
    ): List<Verse> {
        val key = words.joinToString(" ")
        searched.add(key)
        delays[key]?.let { delay(it) }
        if (key in failing) throw DomainException(ErrorCode.STORAGE, "cannot read")
        return (byWords[key] ?: emptyList()).take(limit).map { Verse(it, "texto") }
    }
}

/** Test helper: a provider that records each request and answers through [handler] (call number, request). */
private class Provider(private val handler: suspend (Int, ChatRequest) -> ChatAnswer) :
    AskProvider {
    val requests = mutableListOf<ChatRequest>()

    override suspend fun invoke(request: ChatRequest): ChatAnswer {
        requests.add(request)
        return handler(requests.size, request)
    }

    val synthesisCalls get() = requests.count { isSynthesis(it) }
    val expansionCalls get() = requests.count { !isSynthesis(it) }
}

/** Test helper: expansion answers [expansions] in order (an empty text after them); synthesis answers [answer]. */
private fun scripted(
    vararg expansions: String,
    answer: ChatAnswer = ChatAnswer("respuesta")
): Provider {
    var index = 0
    return Provider { _, request ->
        if (isSynthesis(request)) answer else ChatAnswer(expansions.getOrElse(index++) { "" })
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AskInDetailTest {
    private val settings = FakeSettingsRepository()
    private val logger = RecordingAppLogger()
    private val store = Store()
    private val vectors = NoVectors(UnavailableReason.INDEX_NOT_INSTALLED)
    private val reading = FakeReadingRepository(
        fakeVersion(VERSION, listOf(bookInfo(1, 5, "Génesis"), bookInfo(43, 21, "Juan")), 16)
    )
    private val phases = mutableListOf<DetallePhase>()
    private var skew = 0L

    private fun TestScope.detail(repository: ReadingRepository = reading): AskInDetail {
        val preferences = SearchPreferences(settings, logger)
        return AskInDetail(
            RetrieveVerses(
                SearchSemantic(vectors, reading, preferences, logger),
                SearchExactText(store),
                preferences
            ),
            BuildPassages(repository),
            QuestionReferences(ResolveReference(reading, logger), reading),
            logger,
            now = { testScheduler.currentTime + skew }
        )
    }

    private suspend fun TestScope.execute(
        provider: AskProvider,
        question: String = QUESTION
    ): DetalleOutcome = detail()(question, VERSION, provider) { phases.add(it) }

    @Test
    fun blankQuestionGivesNoVersesWithoutSearchOrCall() = runTest {
        val provider = scripted()

        assertEquals(DetalleOutcome.NoVerses, execute(provider, " \n "))

        assertTrue(provider.requests.isEmpty())
        assertTrue(store.searched.isEmpty())
        assertTrue(phases.isEmpty())
    }

    @Test
    fun enoughVersesInRoundOneStopAtOneExpansionAndOneSynthesis() = runTest {
        store.byWords[QUESTION] = ids(1, 1..12)
        store.byWords["fe"] = ids(2, 3..3)
        val provider = scripted("fe\ngracia\nfe viva")

        val outcome = execute(provider)

        val expected = synthesisOf(QUESTION, lines(1, 1..14) + "\n\n" + lines(2, 1..5))
        assertEquals(
            listOf(ChatRequest(CharlarInstructions.expansion, QUESTION), expected),
            provider.requests
        )
        val sent = (outcome as DetalleOutcome.Answered).sent
        assertEquals(ChatAnswer("respuesta"), outcome.answer)
        assertEquals(19, sent.verses.size)
        assertEquals(VERSION, sent.versionCode)
        assertEquals(listOf("que es la fe", "fe", "gracia", "fe viva"), store.searched)
        assertEquals(
            listOf(DetallePhase.EXPANDING, DetallePhase.SEARCHING, DetallePhase.WRITING),
            phases
        )
    }

    @Test
    fun roundOneRunsEvenWhenTheQuestionAloneFindsEnough() = runTest {
        store.byWords[QUESTION] = ids(1, 1..15)
        val provider = scripted("")

        execute(provider)

        assertEquals(1, provider.expansionCalls)
        assertEquals(1, provider.synthesisCalls)
    }

    @Test
    fun roundsTwoAndThreeRunBelowTenVersesWithTheAgainInstructions() = runTest {
        store.byWords["uno"] = ids(1, 1..1)
        store.byWords["dos"] = ids(1, 3..3)
        store.byWords["tres"] = ids(1, 5..5)
        val provider = scripted("uno", "dos", "tres")

        val outcome = execute(provider)

        assertEquals(
            listOf(
                ChatRequest(CharlarInstructions.expansion, QUESTION),
                ChatRequest(CharlarInstructions.expansionAgain, QUESTION),
                ChatRequest(CharlarInstructions.expansionAgain, QUESTION)
            ),
            provider.requests.take(3)
        )
        assertEquals(4, provider.requests.size)
        assertTrue(outcome is DetalleOutcome.Answered)
        assertEquals(
            listOf(
                DetallePhase.EXPANDING,
                DetallePhase.SEARCHING,
                DetallePhase.EXPANDING,
                DetallePhase.SEARCHING,
                DetallePhase.EXPANDING,
                DetallePhase.SEARCHING,
                DetallePhase.WRITING
            ),
            phases
        )
    }

    @Test
    fun aSecondRoundRunsAtNineVersesAndNotAtTen() = runTest {
        store.byWords["uno"] = ids(1, 1..9)
        val nine = scripted("uno", "dos")

        execute(nine)

        assertEquals(4, nine.requests.size)

        val ten = scripted("uno", "dos")
        store.byWords["uno"] = ids(1, 1..10)
        execute(ten)

        assertEquals(2, ten.requests.size)
    }

    @Test
    fun theQuestionVersesCountTowardsTheTen() = runTest {
        store.byWords[QUESTION] = ids(1, 1..6)
        store.byWords["uno"] = ids(1, 5..10)
        val provider = scripted("uno")

        execute(provider)

        assertEquals(2, provider.requests.size)
    }

    @Test
    fun anEmptyRunMakesThreeExpansionCallsAndNoSynthesis() = runTest {
        val provider = scripted("uno", "dos", "tres")

        val outcome = execute(provider)

        assertEquals(DetalleOutcome.NoVerses, outcome)
        assertEquals(3, provider.expansionCalls)
        assertEquals(0, provider.synthesisCalls)
        assertFalse(DetallePhase.WRITING in phases)
    }

    @Test
    fun namedVersesAfterThreeEmptyRoundsGiveExactlyFourCalls() = runTest {
        val provider = scripted("uno", "dos", "tres")

        val outcome = execute(provider, "Juan 3:16")

        assertEquals(3, provider.expansionCalls)
        assertEquals(1, provider.synthesisCalls)
        assertEquals(synthesisOf("Juan 3:16", "[v:43-3-16] $VERSE_MARKER 16"), provider.requests[3])
        val sent = (outcome as DetalleOutcome.Answered).sent
        assertEquals(listOf(VerseId(43, 3, 16)), sent.verses.map { it.id })
    }

    @Test
    fun anUnusableExpansionAnswerGoesOnWithTheQuestionAlone() = runTest {
        store.byWords[QUESTION] = ids(1, 1..12)
        val provider = scripted("???\n\n")

        val outcome = execute(provider)

        assertEquals(listOf(QUESTION), store.searched)
        assertEquals(synthesisOf(QUESTION, lines(1, 1..14)), provider.requests[1])
        assertTrue(outcome is DetalleOutcome.Answered)
    }

    @Test
    fun aQueryWhoseSearchIsUnavailableIsSkipped() = runTest {
        store.byWords["bueno"] = ids(1, 3..3)
        store.byWords["malo"] = ids(2, 3..3)
        store.failing.add("malo")
        val provider = scripted("malo\nbueno")

        val outcome = execute(provider)

        val sent = (outcome as DetalleOutcome.Answered).sent
        assertEquals(ids(1, 1..5), sent.verses.map { it.id })
    }

    @Test
    fun aRoundCutByTheDeadlineDuringTheCallIsDropped() = runTest {
        store.byWords[QUESTION] = ids(1, 1..3)
        store.byWords["uno"] = ids(2, 3..3)
        val provider = Provider { call, request ->
            if (isSynthesis(request) || call == 1) {
                ChatAnswer(if (call == 1) "uno" else "respuesta")
            } else {
                delay(50 * SECOND)
                ChatAnswer("tarde")
            }
        }

        val outcome = execute(provider)

        assertEquals(40 * SECOND, testScheduler.currentTime)
        assertEquals(3, provider.requests.size)
        val sent = (outcome as DetalleOutcome.Answered).sent
        assertEquals(ids(1, 1..5) + ids(2, 1..5), sent.verses.map { it.id })
    }

    @Test
    fun aRoundCutByTheDeadlineDuringItsSearchesIsDroppedWithItsQueries() = runTest {
        store.byWords[QUESTION] = ids(1, 1..3)
        store.byWords["dos"] = ids(2, 3..3)
        store.delays["dos"] = 50 * SECOND
        val provider = scripted("uno", "dos")

        val outcome = execute(provider)

        assertEquals(3, provider.requests.size)
        val sent = (outcome as DetalleOutcome.Answered).sent
        assertEquals(ids(1, 1..5), sent.verses.map { it.id })
    }

    @Test
    fun noRoundStartsWhenExactlyFortySecondsHavePassed() = runTest {
        store.byWords["uno"] = ids(1, 1..3)
        val provider = Provider { _, request ->
            if (isSynthesis(request)) {
                ChatAnswer("respuesta")
            } else {
                skew = 40 * SECOND
                ChatAnswer("uno")
            }
        }

        val outcome = execute(provider)

        assertEquals(1, provider.expansionCalls)
        assertEquals(1, provider.synthesisCalls)
        assertTrue(outcome is DetalleOutcome.Answered)
        assertEquals(
            listOf(DetallePhase.EXPANDING, DetallePhase.SEARCHING, DetallePhase.WRITING),
            phases
        )
        assertTrue(logger.calls.none { it.message == "round cut off" })
    }

    @Test
    fun theMergeCutsAtTwentyVersesAcrossTheQuestionAndTheQueries() = runTest {
        store.byWords[QUESTION] = ids(2, 1..15)
        store.byWords["uno"] = ids(1, 1..15)
        val provider = scripted("uno")

        val outcome = execute(provider)

        val sent = (outcome as DetalleOutcome.Answered).sent.verses.map { it.id }
        assertEquals(ids(1, 1..12) + ids(2, 1..12), sent)
    }

    @Test
    fun aCutRoundDropsTheQueriesItAlreadyCompleted() = runTest {
        store.byWords[QUESTION] = ids(1, 1..3)
        store.byWords["bueno"] = ids(2, 3..3)
        store.byWords["lento"] = ids(3, 3..3)
        store.delays["lento"] = 50 * SECOND
        val provider = scripted("uno", "bueno\nlento")

        val outcome = execute(provider)

        assertEquals(listOf("que es la fe", "uno", "bueno", "lento"), store.searched.take(4))
        val sent = (outcome as DetalleOutcome.Answered).sent
        assertEquals(ids(1, 1..5), sent.verses.map { it.id })
    }

    @Test
    fun foundVersesThatCannotBeReadGiveNoVersesAndNoSynthesis() = runTest {
        store.byWords[QUESTION] = ids(1, 1..3)
        val broken = object : ReadingRepository by reading {
            override suspend fun verses(versionCode: String, ref: ChapterRef): List<Verse> =
                throw DomainException(ErrorCode.STORAGE, "cannot read")
        }
        val provider = scripted()

        val outcome = detail(broken)(QUESTION, VERSION, provider) { phases.add(it) }

        assertEquals(DetalleOutcome.NoVerses, outcome)
        assertEquals(3, provider.expansionCalls)
        assertEquals(0, provider.synthesisCalls)
    }

    @Test
    fun cancellingTheCallerAtTheDeadlineRethrowsInsteadOfDroppingTheRound() = runTest {
        store.byWords[QUESTION] = ids(1, 1..3)
        val provider = Provider { _, _ -> awaitCancellation() }
        val job = async(start = CoroutineStart.UNDISPATCHED) { execute(provider) }
        launch {
            delay(40 * SECOND)
            job.cancel()
        }

        advanceUntilIdle()

        assertTrue(job.isCancelled)
        assertEquals(1, provider.requests.size)
    }

    @Test
    fun cancellingTheCallerAtTheRunLimitRethrowsInsteadOfTimingOut() = runTest {
        store.byWords[QUESTION] = ids(1, 1..12)
        val provider = Provider { _, request ->
            if (isSynthesis(request)) awaitCancellation() else ChatAnswer("")
        }
        val job = async(start = CoroutineStart.UNDISPATCHED) { execute(provider) }
        launch {
            delay(60 * SECOND)
            job.cancel()
        }

        advanceUntilIdle()

        assertTrue(job.isCancelled)
    }

    @Test
    fun aCutRoundOneStillAnswersWithTheQuestionVerses() = runTest {
        store.byWords[QUESTION] = ids(1, 1..3)
        val provider = Provider { _, request ->
            if (isSynthesis(request)) ChatAnswer("respuesta") else awaitCancellation()
        }

        val outcome = execute(provider)

        assertEquals(2, provider.requests.size)
        assertTrue(outcome is DetalleOutcome.Answered)
    }

    @Test
    fun theSynthesisGetsWhatIsLeftOfSixtySecondsAndNoMore() = runTest {
        store.byWords[QUESTION] = ids(1, 1..3)
        val fits = Provider { _, request ->
            if (isSynthesis(request)) {
                delay(19 * SECOND)
                ChatAnswer("respuesta")
            } else {
                awaitCancellation()
            }
        }
        assertTrue(execute(fits) is DetalleOutcome.Answered)
        assertEquals(59 * SECOND, testScheduler.currentTime)
    }

    @Test
    fun aSynthesisPastTheLimitFailsWithTimeoutAndIsCancelled() = runTest {
        store.byWords[QUESTION] = ids(1, 1..3)
        var cancelled = false
        val provider = Provider { _, request ->
            if (isSynthesis(request)) {
                try {
                    awaitCancellation()
                } finally {
                    cancelled = true
                }
            } else {
                delay(30 * SECOND)
                ChatAnswer("uno")
            }
        }

        val outcome = execute(provider)

        assertEquals(DetalleOutcome.Failed(ErrorCode.TIMEOUT), outcome)
        assertEquals(60 * SECOND, testScheduler.currentTime)
        assertTrue(cancelled)
        assertEquals(3, provider.requests.size)
    }

    @Test
    fun theClockStartsAfterTheLocalSearchOfTheQuestion() = runTest {
        store.byWords[QUESTION] = ids(1, 1..3)
        store.delays[QUESTION] = 5 * SECOND
        val provider = Provider { _, request ->
            if (isSynthesis(request)) ChatAnswer("respuesta") else awaitCancellation()
        }

        execute(provider)

        assertEquals(45 * SECOND, testScheduler.currentTime)
    }

    @Test
    fun everyProviderErrorOfTheExpansionEndsTheRunWithItsCode() = runTest {
        store.byWords[QUESTION] = ids(1, 1..12)
        for (code in PROVIDER_CODES) {
            val provider = Provider { _, _ -> throw DomainException(code, "failed") }

            assertEquals(DetalleOutcome.Failed(code), execute(provider))

            assertEquals(1, provider.requests.size)
        }
    }

    @Test
    fun everyProviderErrorOfTheSynthesisIsReturnedWithItsCode() = runTest {
        store.byWords[QUESTION] = ids(1, 1..12)
        for (code in PROVIDER_CODES) {
            val provider = Provider { _, request ->
                if (isSynthesis(request)) throw DomainException(code, "failed") else ChatAnswer("")
            }

            assertEquals(DetalleOutcome.Failed(code), execute(provider))

            assertEquals(2, provider.requests.size)
        }
    }

    @Test
    fun anUnavailableLocalSearchSendsNothing() = runTest {
        vectors.reason = UnavailableReason.MODEL_MISSING
        val provider = scripted()

        assertEquals(DetalleOutcome.SearchUnavailable, execute(provider))

        assertTrue(provider.requests.isEmpty())
        assertEquals(listOf(DetallePhase.EXPANDING), phases)
    }

    @Test
    fun aFailingStoreOfTheQuestionSearchSendsNothing() = runTest {
        store.failing.add(QUESTION)
        val provider = scripted()

        assertEquals(DetalleOutcome.SearchUnavailable, execute(provider))

        assertTrue(provider.requests.isEmpty())
    }

    @Test
    fun theTruncatedFlagPassesThroughUnchanged() = runTest {
        store.byWords[QUESTION] = ids(1, 1..12)
        val answer = ChatAnswer("a medias", truncated = true)

        val outcome = execute(scripted("", answer = answer))

        assertEquals(answer, (outcome as DetalleOutcome.Answered).answer)
    }

    @Test
    fun cancellationOfTheExpansionCallPropagates() = runTest {
        store.byWords[QUESTION] = ids(1, 1..3)
        val provider = Provider { _, _ -> throw CancellationException("stop") }

        assertCancelled { execute(provider) }
        assertEquals(1, provider.requests.size)
    }

    @Test
    fun cancellationOfTheSynthesisCallPropagates() = runTest {
        store.byWords[QUESTION] = ids(1, 1..12)
        val provider = Provider { _, request ->
            if (isSynthesis(request)) throw CancellationException("stop") else ChatAnswer("")
        }

        assertCancelled { execute(provider) }
        assertEquals(2, provider.requests.size)
    }

    @Test
    fun cancellingTheCallerWhileTheSynthesisRunsCancelsTheCall() = runTest {
        store.byWords[QUESTION] = ids(1, 1..12)
        val started = CompletableDeferred<Unit>()
        var cancelled = false
        val provider = Provider { _, request ->
            if (isSynthesis(request)) {
                started.complete(Unit)
                try {
                    awaitCancellation()
                } finally {
                    cancelled = true
                }
            } else {
                ChatAnswer("")
            }
        }
        val job = async(start = CoroutineStart.UNDISPATCHED) { execute(provider) }
        runCurrent()
        started.await()

        job.cancel()
        advanceUntilIdle()

        assertTrue(cancelled)
        assertTrue(job.isCancelled)
    }

    @Test
    fun noLogHoldsTheQuestionAQueryAVerseOrTheAnswer() = runTest {
        store.byWords["zxqquery"] = ids(1, 1..2)
        store.byWords["zxqask"] = ids(1, 1..5)
        val provider = scripted("zxqquery\n- zxqother", answer = ChatAnswer("zxqanswer"))
        execute(provider, "zxqask")
        val failing = Provider { _, _ -> throw DomainException(ErrorCode.NETWORK, "zxqmessage") }
        execute(failing, "zxqask")
        vectors.reason = UnavailableReason.MODEL_MISSING
        execute(provider, "zxqask")

        assertTrue(logger.calls.isNotEmpty())
        val logged = logger.calls.joinToString("\n") { "${it.tag} ${it.message} ${it.fields}" }
        val secrets = listOf(
            "zxqask",
            "zxqquery",
            "zxqother",
            "zxqanswer",
            VERSE_MARKER,
            "zxqmessage"
        )
        for (secret in secrets) {
            assertFalse("log holds $secret", logged.contains(secret, ignoreCase = true))
        }
    }

    private suspend fun assertCancelled(block: suspend () -> Unit) {
        try {
            block()
            fail("expected a cancellation")
        } catch (expected: CancellationException) {
            assertEquals("stop", expected.message)
        }
    }

    private companion object {
        val PROVIDER_CODES = listOf(
            ErrorCode.NETWORK,
            ErrorCode.AUTHENTICATION,
            ErrorCode.RATE_LIMIT,
            ErrorCode.TIMEOUT,
            ErrorCode.SERVER
        )
    }
}
