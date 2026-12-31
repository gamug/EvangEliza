package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.KnownSecrets
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.provider.ChatAnswer
import io.github.gamug.evangeliza.domain.provider.ProviderKeys
import io.github.gamug.evangeliza.domain.provider.ProviderSelection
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
import io.github.gamug.evangeliza.testing.FakeUserKeyRepository
import io.github.gamug.evangeliza.testing.RecordingAppLogger
import io.github.gamug.evangeliza.testing.RecordingLogSink
import io.github.gamug.evangeliza.testing.RecordingProviders
import io.github.gamug.evangeliza.testing.assertAbsent
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val DETAIL_VERSION = "rvg_2004"
private const val DETAIL_KEY = "fake-detail-key-for-tests"
private const val TYPED = "que es\r\n\r\nla fe"
private const val ONE_LINE = "que es la fe"

/** Test helper: the semantic search is not installed, so queries run on exact words alone. */
private class DetailVectors : SemanticSearch {
    override val state: StateFlow<SearchEngineState> = MutableStateFlow(SearchEngineState.Idle)

    override fun start() = Unit

    override suspend fun repair(versionCode: String) = Unit

    override suspend fun awaitEngine(versionCode: String): SearchEngineState =
        SearchEngineState.Unavailable(UnavailableReason.INDEX_NOT_INSTALLED)
}

/** Test helper: every query finds the same verses. */
private class DetailStore(private val ids: List<VerseId>) : ExactTextRepository {
    val searched = mutableListOf<String>()

    override suspend fun findVerses(
        versionCode: String,
        words: List<String>,
        limit: Int
    ): List<Verse> {
        searched.add(words.joinToString(" "))
        return ids.take(limit).map { Verse(it, "texto") }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AnswerInDetailTest {
    private val settings = FakeSettingsRepository()
    private val saved = FakeUserKeyRepository()
    private val providers = RecordingProviders()
    private val store = DetailStore(listOf(VerseId(1, 1, 1), VerseId(1, 1, 2)))
    private val reading = FakeReadingRepository(
        fakeVersion(DETAIL_VERSION, listOf(bookInfo(1, 5, "Génesis")), 16)
    )

    private fun TestScope.answer(logger: AppLogger = RecordingAppLogger()): AnswerInDetail {
        val io = StandardTestDispatcher(testScheduler)
        val preferences = SearchPreferences(settings, logger)
        val ask = AskInDetail(
            RetrieveVerses(
                SearchSemantic(DetailVectors(), reading, preferences, logger),
                SearchExactText(store),
                preferences
            ),
            BuildPassages(reading),
            QuestionReferences(ResolveReference(reading, logger), reading),
            logger,
            now = { testScheduler.currentTime }
        )
        val keys = ProviderKeys(saved, "", logger = logger, knownSecrets = KnownSecrets())
        val selected = SelectedProvider(ProviderSelection(settings), keys, providers, io)
        return AnswerInDetail(ask, selected, io)
    }

    private suspend fun TestScope.run(
        question: String = TYPED,
        logger: AppLogger = RecordingAppLogger()
    ): DetalleOutcome = answer(logger)(question, DETAIL_VERSION) { }

    private fun isSynthesis(content: String) = content.startsWith("Pregunta:")

    @Test
    fun lineBreaksBecomeOneSpaceInEveryRequest() = runTest {
        saved.keys["deepseek"] = DETAIL_KEY

        val outcome = run()

        assertTrue(outcome is DetalleOutcome.Answered)
        val (synthesis, expansions) = providers.requests.partition { isSynthesis(it.content) }
        assertTrue(expansions.isNotEmpty())
        expansions.forEach { assertEquals(ONE_LINE, it.content) }
        assertEquals(1, synthesis.size)
        assertTrue(synthesis.single().content.startsWith("Pregunta:\n$ONE_LINE\n\nVersículos:\n"))
    }

    @Test
    fun aMissingKeyFailsWithAuthenticationAndSendsNothing() = runTest {
        assertEquals(DetalleOutcome.Failed(ErrorCode.AUTHENTICATION), run())

        assertTrue(providers.requests.isEmpty())
    }

    @Test
    fun aDatabaseTimeoutReadingTheKeyIsNotAProviderTimeout() = runTest {
        saved.getFailure = ErrorCode.TIMEOUT

        assertEquals(DetalleOutcome.Failed(ErrorCode.STORAGE), run())

        assertTrue(providers.requests.isEmpty())
    }

    @Test
    fun aProviderTimeoutStaysATimeout() = runTest {
        saved.keys["deepseek"] = DETAIL_KEY
        providers.handler = { throw DomainException(ErrorCode.TIMEOUT, "provider failed") }

        assertEquals(DetalleOutcome.Failed(ErrorCode.TIMEOUT), run())
    }

    @Test
    fun aBlankQuestionGivesNoVersesAndSendsNothing() = runTest {
        saved.keys["deepseek"] = DETAIL_KEY

        assertEquals(DetalleOutcome.NoVerses, run("\n \n"))

        assertTrue(providers.requests.isEmpty())
        assertTrue(store.searched.isEmpty())
    }

    @Test
    fun noKeyOrQuestionReachesTheLog() = runTest {
        val sink = RecordingLogSink()
        val logger = RedactingLogger(sink)
        saved.keys["deepseek"] = DETAIL_KEY
        providers.handler = { ChatAnswer("respuesta") }

        run(logger = logger)
        providers.handler = { throw DomainException(ErrorCode.SERVER, "provider failed") }
        run(logger = logger)

        assertTrue(sink.entries.isNotEmpty())
        sink.entries.forEach {
            val text = "${it.tag}\n${it.text}"
            assertAbsent("log", text, DETAIL_KEY)
            assertAbsent("log", text, ONE_LINE)
            assertAbsent("log", text, TYPED)
        }
    }
}
