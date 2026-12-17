package io.github.gamug.evangeliza.ui.reader

import androidx.lifecycle.SavedStateHandle
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.GetBooks
import io.github.gamug.evangeliza.domain.reading.GetChapter
import io.github.gamug.evangeliza.domain.reading.ResolveReadingVersion
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.MainDispatcherRule
import io.github.gamug.evangeliza.testing.RecordingLogSink
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReaderViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val books = listOf(
        bookInfo(1, chapterCount = 50, name = "Génesis"),
        bookInfo(2, chapterCount = 40, name = "Éxodo")
    )
    private val repository = FakeReadingRepository(fakeVersion("rvg_2004", books))
    private val sink = RecordingLogSink()
    private val time = TestTimeSource()

    private fun viewModel(
        source: FakeReadingRepository = repository,
        savedState: SavedStateHandle = SavedStateHandle(),
        debug: Boolean = true
    ) = ReaderViewModel(
        resolveVersion = ResolveReadingVersion(source),
        getBooks = GetBooks(source),
        getChapter = GetChapter(source),
        timing = ReaderTiming(debug, RedactingLogger(sink)),
        savedState = savedState,
        timeSource = time
    )

    private fun run(block: suspend TestScope.() -> Unit) =
        runTest(mainDispatcherRule.testDispatcher) { block() }

    private fun loaded(viewModel: ReaderViewModel) = viewModel.state.value as ReaderUiState.Loaded

    private fun shown(viewModel: ReaderViewModel): ChapterRef =
        loaded(viewModel).chapter.let { ChapterRef(it.book.number, it.number) }

    @Test
    fun startsAtGenesisOneInTheDefaultVersion() = run {
        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(ChapterRef(1, 1), shown(viewModel))
        assertEquals("rvg_2004", loaded(viewModel).chapter.version.code)
    }

    @Test
    fun aNewTestamentVersionStartsAtItsFirstBook() = run {
        val matthew = bookInfo(40, chapterCount = 28, name = "Mateo")
        val source = FakeReadingRepository(fakeVersion("rv_1858", listOf(matthew)))

        val viewModel = viewModel(source)
        advanceUntilIdle()

        assertEquals(ChapterRef(40, 1), shown(viewModel))
    }

    @Test
    fun nextAndPreviousMoveOneChapterInTheBook() = run {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.next()
        advanceUntilIdle()
        assertEquals(ChapterRef(1, 2), shown(viewModel))

        viewModel.previous()
        advanceUntilIdle()
        assertEquals(ChapterRef(1, 1), shown(viewModel))
    }

    @Test
    fun nextAndPreviousStopAtTheEndsOfTheBook() = run {
        val savedState = SavedStateHandle()
        val viewModel = viewModel(savedState = savedState)
        viewModel.open(ChapterRef(1, 50))
        advanceUntilIdle()
        val last = viewModel.state.value
        val calls = repository.calls

        viewModel.next()
        advanceUntilIdle()

        assertEquals(last, viewModel.state.value)
        assertEquals(calls, repository.calls)
        assertEquals(50, savedState.get<Int>("chapter"))

        viewModel.open(ChapterRef(2, 1))
        advanceUntilIdle()
        val first = viewModel.state.value
        val callsAtStart = repository.calls

        viewModel.previous()
        advanceUntilIdle()

        assertEquals(first, viewModel.state.value)
        assertEquals(callsAtStart, repository.calls)
        assertEquals(2, savedState.get<Int>("book"))
    }

    @Test
    fun theShownChapterStaysWhileTheNextOneLoads() = run {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.next()

        assertTrue(loaded(viewModel).pending)
        assertEquals(1, loaded(viewModel).chapter.number)
    }

    @Test
    fun aFailureKeepsThePositionAndRetryRecovers() = run {
        val savedState = SavedStateHandle()
        val viewModel = viewModel(savedState = savedState)
        advanceUntilIdle()

        repository.failWith = DomainException(ErrorCode.TIMEOUT, "slow")
        viewModel.next()
        advanceUntilIdle()

        assertTrue(viewModel.state.value is ReaderUiState.Error)
        assertEquals(1, savedState.get<Int>("chapter"))

        repository.failWith = null
        viewModel.retry()
        advanceUntilIdle()

        assertEquals(ChapterRef(1, 2), shown(viewModel))
    }

    @Test
    fun anErrorNamesTheRequestedChapter() = run {
        val viewModel = viewModel()
        viewModel.open(ChapterRef(1, 99))
        advanceUntilIdle()

        assertEquals(
            ReaderUiState.Error("Génesis 99", ErrorCode.VALIDATION),
            viewModel.state.value
        )
    }

    @Test
    fun restoresTheSavedPosition() = run {
        val viewModel = viewModel(savedState = SavedStateHandle(mapOf("book" to 2, "chapter" to 3)))
        advanceUntilIdle()

        assertEquals(ChapterRef(2, 3), shown(viewModel))
    }

    // The screen scrolls to the top for a new request id, so a restored chapter must keep its own.
    @Test
    fun aRestoredChapterKeepsItsRequestId() = run {
        val savedState = SavedStateHandle()
        val before = viewModel(savedState = savedState)
        advanceUntilIdle()
        before.next()
        advanceUntilIdle()

        val after = viewModel(savedState = savedState)
        advanceUntilIdle()

        assertEquals(loaded(before).requestId, loaded(after).requestId)
        after.next()
        advanceUntilIdle()
        assertEquals(loaded(before).requestId + 1, loaded(after).requestId)
    }

    @Test
    fun openingAVerseAsksForTheScrollOnce() = run {
        val viewModel = viewModel()
        viewModel.open(ChapterRef(1, 2), verse = 3)
        advanceUntilIdle()
        assertEquals(3, loaded(viewModel).scrollToVerse)

        viewModel.onScrolledToVerse()

        assertNull(loaded(viewModel).scrollToVerse)
    }

    @Test
    fun logsTheElapsedTimeOncePerSelection() = run {
        val viewModel = viewModel()
        advanceUntilIdle()
        time += 120.milliseconds

        viewModel.onChapterDrawn(loaded(viewModel).requestId)
        viewModel.onChapterDrawn(loaded(viewModel).requestId)

        assertEquals(1, sink.entries.size)
        assertEquals("ReaderTiming", sink.entries.single().tag)
        assertTrue(sink.entries.single().text.contains("elapsed_ms=120"))
    }

    @Test
    fun logsNothingOutsideDebugBuilds() = run {
        val viewModel = viewModel(debug = false)
        advanceUntilIdle()

        viewModel.onChapterDrawn(loaded(viewModel).requestId)

        assertTrue(sink.entries.isEmpty())
    }
}
