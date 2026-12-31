package io.github.gamug.evangeliza.domain.search.semantic

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.index.IndexRejection
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.settings.SearchPreferences
import io.github.gamug.evangeliza.domain.settings.SettingKeys
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.RecordingAppLogger
import io.github.gamug.evangeliza.testing.TestIndexes
import io.github.gamug.evangeliza.testing.VERSE_MARKER
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val VERSION = "rvg_2004"
private const val VERSES_IN_CHAPTER = 16

/** Test helper: a [SemanticSearch] that answers [answer] and counts the questions. */
private class AnsweringSearch(var answer: () -> SearchEngineState) : SemanticSearch {
    var asked = 0
    override val state: StateFlow<SearchEngineState> = MutableStateFlow(SearchEngineState.Idle)

    override fun start() = Unit

    override suspend fun repair(versionCode: String) = Unit

    override suspend fun awaitEngine(versionCode: String): SearchEngineState {
        asked++
        return answer()
    }
}

/** Test helper: an encoder that records the queries and may fail. */
private class ScriptedEncoder(private val failure: Throwable? = null) : QueryEncoder {
    val queries = mutableListOf<String>()

    override suspend fun encode(query: String): FloatArray {
        queries.add(query)
        failure?.let { throw it }
        return TestIndexes.axis(2)
    }

    override fun close() = Unit
}

class SearchSemanticTest {
    private val encoder = ScriptedEncoder()
    private val settings = FakeSettingsRepository()
    private val logger = RecordingAppLogger()
    private val reading = FakeReadingRepository(
        fakeVersion(VERSION, listOf(bookInfo(43, 3), bookInfo(1, 1)), VERSES_IN_CHAPTER)
    )
    private val search = AnsweringSearch { ready(encoder) }

    private fun ready(with: QueryEncoder) = SearchEngineState.Ready(
        SemanticEngine(VERSION, with, TestIndexes.loaded())
    )

    private fun useCase(repository: FakeReadingRepository = reading) =
        SearchSemantic(search, repository, SearchPreferences(settings, logger), logger)

    private fun SemanticSearchResult.matches() = (this as SemanticSearchResult.Found).matches

    @Test
    fun theQueryReachesTheEngineUnchanged() = runTest {
        useCase()("  Una Pregunta?  ", VERSION)

        assertEquals(listOf("  Una Pregunta?  "), encoder.queries)
    }

    @Test
    fun theClosestVerseComesFirstWithItsText() = runTest {
        val matches = useCase()("q", VERSION, limit = 3).matches()

        assertEquals(VerseId(43, 3, 16), matches.first().id)
        assertEquals("$VERSE_MARKER 16", matches.first().text)
        assertEquals(VERSION, matches.first().versionCode)
        assertEquals(matches.sortedByDescending { it.score }, matches)
    }

    @Test
    fun theLimitComesFromThePreferencesAndAnExplicitLimitWins() = runTest {
        assertEquals(TestIndexes.verseIds.size, useCase()("q", VERSION).matches().size)

        settings.stored[SettingKeys.SearchMaxResultsKey.name] = "5"
        assertEquals(1, useCase()("q", VERSION, limit = 1).matches().size)
    }

    @Test
    fun aVerseMissingFromTheDatabaseIsSkippedAndOnlyTheCountIsLogged() = runTest {
        val onlyJohn = FakeReadingRepository(fakeVersion(VERSION, listOf(bookInfo(43, 3)), 16))

        val matches = useCase(onlyJohn)("q", VERSION, limit = 3).matches()

        assertEquals(listOf(VerseId(43, 3, 16)), matches.map { it.id })
        val logged = logger.calls.single { it.level == LogLevel.WARN }
        assertEquals(mapOf<String, Any?>("count" to 2), logged.fields)
    }

    @Test
    fun anUnavailableEngineIsReturnedWithItsReason() = runTest {
        search.answer = {
            SearchEngineState.Unavailable(
                UnavailableReason.INDEX_REJECTED,
                IndexRejection.TRUNCATED
            )
        }

        assertEquals(
            SemanticSearchResult.Unavailable(
                UnavailableReason.INDEX_REJECTED,
                IndexRejection.TRUNCATED
            ),
            useCase()("q", VERSION)
        )
    }

    @Test
    fun anEngineFailureBecomesFailedUnknownAndLogsOnlyTheClass() = runTest {
        search.answer = { ready(ScriptedEncoder(IllegalStateException("secret verse text"))) }

        val result = useCase()("q", VERSION)

        assertEquals(SemanticSearchResult.Failed(ErrorCode.UNKNOWN), result)
        assertTrue(logger.calls.none { "secret" in it.message || "secret" in it.fields.toString() })
        assertTrue(logger.calls.any { it.fields["error"] == "IllegalStateException" })
    }

    @Test
    fun aDomainExceptionKeepsItsCode() = runTest {
        reading.failWith = DomainException(ErrorCode.STORAGE, "read failed")

        assertEquals(
            SemanticSearchResult.Failed(ErrorCode.STORAGE),
            useCase()("q", VERSION)
        )
    }

    @Test
    fun aBlankQueryGivesNothingWithoutTouchingTheEngine() = runTest {
        val result = useCase()("   ", VERSION)

        assertEquals(SemanticSearchResult.Found(emptyList()), result)
        assertEquals(0, search.asked)
        assertTrue(encoder.queries.isEmpty())
        assertFalse(reading.calls > 0)
    }
}
