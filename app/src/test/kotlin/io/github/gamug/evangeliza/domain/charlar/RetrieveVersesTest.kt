package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.index.IndexContent
import io.github.gamug.evangeliza.core.index.IndexReader
import io.github.gamug.evangeliza.core.index.IndexRow
import io.github.gamug.evangeliza.core.index.IndexWriter
import io.github.gamug.evangeliza.core.index.LoadedIndex
import io.github.gamug.evangeliza.core.index.PinnedIndexIdentity
import io.github.gamug.evangeliza.core.search.Int8Quantizer
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.search.ExactTextRepository
import io.github.gamug.evangeliza.domain.search.SearchExactText
import io.github.gamug.evangeliza.domain.search.semantic.QueryEncoder
import io.github.gamug.evangeliza.domain.search.semantic.SearchEngineState
import io.github.gamug.evangeliza.domain.search.semantic.SearchSemantic
import io.github.gamug.evangeliza.domain.search.semantic.SemanticEngine
import io.github.gamug.evangeliza.domain.search.semantic.SemanticSearch
import io.github.gamug.evangeliza.domain.search.semantic.UnavailableReason
import io.github.gamug.evangeliza.domain.settings.SearchPreferences
import io.github.gamug.evangeliza.domain.settings.SettingKeys
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.RecordingAppLogger
import io.github.gamug.evangeliza.testing.TestIndexes
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import java.nio.ByteBuffer
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

private const val VERSION = "rvg_2004"
private const val INDEXED = 8
private const val DEFAULT_K = 15
private const val SMALL_K = 5

private fun v(verse: Int) = VerseId(1, 1, verse)

/** Test helper: a [SemanticSearch] that answers [answer]. */
private class AnsweringSearch(var answer: () -> SearchEngineState) : SemanticSearch {
    override val state: StateFlow<SearchEngineState> = MutableStateFlow(SearchEngineState.Idle)

    override fun start() = Unit

    override suspend fun repair(versionCode: String) = Unit

    override suspend fun awaitEngine(versionCode: String): SearchEngineState = answer()
}

/** Test helper: an encoder that puts the first verse of the index closest and may fail. */
private class FirstAxisEncoder(private val failure: Throwable? = null) : QueryEncoder {
    override suspend fun encode(query: String): FloatArray {
        failure?.let { throw it }
        return TestIndexes.axis(0)
    }

    override fun close() = Unit
}

/** Test helper: an exact-text store that holds [verses] in Bible order and records the limits asked. */
private class StoredVerses(var verses: List<VerseId> = emptyList()) : ExactTextRepository {
    val limits = mutableListOf<Int>()
    var failure: DomainException? = null
    var cancel = false

    override suspend fun findVerses(
        versionCode: String,
        words: List<String>,
        limit: Int
    ): List<Verse> {
        limits.add(limit)
        if (cancel) throw CancellationException("cancelled")
        failure?.let { throw it }
        return verses.take(limit).map { Verse(it, "texto") }
    }
}

class RetrieveVersesTest {
    private val settings = FakeSettingsRepository()
    private val logger = RecordingAppLogger()
    private val stored = StoredVerses()
    private val reading = FakeReadingRepository(
        fakeVersion(VERSION, listOf(bookInfo(1, 1)), 16)
    )
    private val search = AnsweringSearch { ready(FirstAxisEncoder()) }

    /** Eight verses 1-1-1 to 1-1-8 whose vectors are the unit axes, so the query finds 1-1-1 first. */
    private fun index(): LoadedIndex {
        val rows = (1..INDEXED).map {
            IndexRow(v(it), Int8Quantizer.quantize(TestIndexes.axis(it - 1)))
        }
        val bytes = IndexWriter.encode(
            IndexContent(PinnedIndexIdentity.V1, TestIndexes.BUNDLED, TestIndexes.DIMENSION, rows)
        )
        return IndexReader.read(
            ByteBuffer.wrap(bytes),
            TestIndexes.expectation(),
            verifyPayload = true
        )
    }

    private fun ready(encoder: QueryEncoder) =
        SearchEngineState.Ready(SemanticEngine(VERSION, encoder, index()))

    private fun retrieve(): RetrieveVerses {
        val preferences = SearchPreferences(settings, logger)
        return RetrieveVerses(
            SearchSemantic(search, reading, preferences, logger),
            SearchExactText(stored),
            preferences
        )
    }

    private suspend fun found(query: String = "fe y gracia"): List<VerseId> =
        (retrieve()(query, VERSION) as QueryVerses.Found).ids

    private fun setK(value: Int) {
        settings.stored[SettingKeys.SearchMaxResultsKey.name] = value.toString()
    }

    private fun outside(range: IntRange) = range.map { v(it) }

    @Test
    fun bothListsAreFusedAndAVerseInBothComesFirst() = runTest {
        setK(SMALL_K)
        stored.verses = listOf(v(12), v(1))

        val ids = found()

        assertEquals(v(1), ids.first())
        assertEquals(v(12), ids[1])
        assertEquals(SMALL_K + 1, ids.size)
        assertEquals(ids.distinct(), ids)
    }

    @Test
    fun anExactListThatWasCutOffIsLeftOutOfTheFusion() = runTest {
        setK(SMALL_K)
        stored.verses = outside(9..16)

        val ids = found()

        assertEquals(SMALL_K, ids.size)
        assertEquals(v(1), ids.first())
        assertTrue(ids.none { it.verse > INDEXED })
    }

    @Test
    fun anExactListThatWasNotCutOffIsFusedWithTheSemanticList() = runTest {
        setK(SMALL_K)
        stored.verses = outside(9..12)

        val ids = found()

        assertTrue(ids.containsAll(outside(9..12)))
        assertEquals(SMALL_K + 4, ids.size)
    }

    @Test
    fun aQuestionWithTooManyWordsCountsAsAnEmptyExactList() = runTest {
        setK(SMALL_K)
        stored.verses = outside(9..10)
        val question = (1..40).joinToString(" ") { "palabra$it" }

        val ids = found(question)

        assertEquals(SMALL_K, ids.size)
        assertEquals(v(1), ids.first())
        assertTrue(stored.limits.isEmpty())
    }

    @Test
    fun withoutTheVectorsTheExactListAloneIsUsedInTheOrderReturned() = runTest {
        search.answer = { SearchEngineState.Unavailable(UnavailableReason.INDEX_NOT_INSTALLED) }
        setK(SMALL_K)
        stored.verses = listOf(v(9), v(3), v(7), v(1), v(5), v(2), v(4))

        val ids = found()

        assertEquals(listOf(v(9), v(3), v(7), v(1), v(5)), ids)
    }

    @Test
    fun withoutTheVectorsAnEmptyExactListGivesAFoundEmptyList() = runTest {
        search.answer = { SearchEngineState.Unavailable(UnavailableReason.INDEX_NOT_INSTALLED) }

        assertEquals(QueryVerses.Found(emptyList()), retrieve()("fe", VERSION))
    }

    @Test
    fun withoutTheVectorsAFailingExactSearchIsUnavailable() = runTest {
        search.answer = { SearchEngineState.Unavailable(UnavailableReason.INDEX_NOT_INSTALLED) }
        stored.failure = DomainException(ErrorCode.STORAGE, "read failed")

        assertEquals(QueryVerses.Unavailable, retrieve()("fe", VERSION))
    }

    @Test
    fun everyOtherReasonIsUnavailable() = runTest {
        stored.verses = outside(9..10)
        for (reason in UnavailableReason.entries.filter {
            it !=
                UnavailableReason.INDEX_NOT_INSTALLED
        }) {
            search.answer = { SearchEngineState.Unavailable(reason) }

            assertEquals(reason.name, QueryVerses.Unavailable, retrieve()("fe", VERSION))
        }
    }

    @Test
    fun aFailedSemanticSearchIsUnavailable() = runTest {
        stored.verses = outside(9..10)
        search.answer = { ready(FirstAxisEncoder(IllegalStateException("engine"))) }

        assertEquals(QueryVerses.Unavailable, retrieve()("fe", VERSION))
    }

    @Test
    fun aFailingExactSearchIsUnavailableEvenWhenMeaningSearchFoundVerses() = runTest {
        setK(SMALL_K)
        stored.failure = DomainException(ErrorCode.STORAGE, "read failed")

        assertEquals(QueryVerses.Unavailable, retrieve()("fe", VERSION))
    }

    @Test
    fun theSettingIsTheLimitOfBothSearches() = runTest {
        retrieve()("fe", VERSION)
        assertEquals(listOf(DEFAULT_K + 1), stored.limits)
        assertEquals(INDEXED, found().size)

        stored.limits.clear()
        setK(SMALL_K + 1)
        assertEquals(SMALL_K + 1, found().size)
        assertEquals(listOf(SMALL_K + 2), stored.limits)
    }

    @Test
    fun cancellationOfTheExactSearchIsNotSwallowed() = runTest {
        stored.cancel = true

        try {
            retrieve()("fe", VERSION)
            fail("expected CancellationException")
        } catch (expected: CancellationException) {
            assertEquals("cancelled", expected.message)
        }
    }

    @Test
    fun cancellationOfTheExactSearchWithoutTheVectorsIsNotSwallowed() = runTest {
        search.answer = { SearchEngineState.Unavailable(UnavailableReason.INDEX_NOT_INSTALLED) }
        stored.cancel = true

        try {
            retrieve()("fe", VERSION)
            fail("expected CancellationException")
        } catch (expected: CancellationException) {
            assertEquals("cancelled", expected.message)
        }
    }

    @Test
    fun cancellationOfTheSemanticSearchIsNotSwallowed() = runTest {
        search.answer = { throw CancellationException("cancelled") }

        try {
            retrieve()("fe", VERSION)
            fail("expected CancellationException")
        } catch (expected: CancellationException) {
            assertEquals("cancelled", expected.message)
        }
    }
}
