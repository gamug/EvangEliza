package io.github.gamug.evangeliza.ui.reader

import androidx.lifecycle.SavedStateHandle
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.PassageAvailability
import io.github.gamug.evangeliza.domain.reading.ReadingPlace
import io.github.gamug.evangeliza.domain.reading.ReadingProgress
import io.github.gamug.evangeliza.domain.settings.ActiveVersion
import io.github.gamug.evangeliza.domain.settings.SettingKeys
import io.github.gamug.evangeliza.domain.settings.TabsCardNotice
import io.github.gamug.evangeliza.testing.FakeReadingProgressRepository
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.MainDispatcherRule
import io.github.gamug.evangeliza.testing.RecordingLogSink
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TestTimeSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    private val settings = FakeSettingsRepository()
    private val tabsCard = TabsCardNotice(settings, RedactingLogger(sink))
    private val progressRepository = FakeReadingProgressRepository()
    private val progress = ReadingProgress(progressRepository, RedactingLogger(sink))
    private val active = ActiveVersion(settings, RedactingLogger(sink))

    private fun viewModel(
        source: FakeReadingRepository = repository,
        savedState: SavedStateHandle = SavedStateHandle(),
        debug: Boolean = true
    ) = ReaderViewModel(
        useCases = ReaderUseCases(source, progress, active),
        timing = ReaderTiming(debug, RedactingLogger(sink)),
        savedState = savedState,
        tabsCard = tabsCard,
        timeSource = time
    )

    private fun run(block: suspend TestScope.() -> Unit) =
        runTest(mainDispatcherRule.testDispatcher) { block() }

    private fun loaded(viewModel: ReaderViewModel) = viewModel.state.value as ReaderUiState.Loaded

    private fun shown(viewModel: ReaderViewModel): ChapterRef =
        loaded(viewModel).chapter.let { ChapterRef(it.book.number, it.number) }

    @Test
    fun showsThePendingTabsCardUntilItIsDismissed() = run {
        settings.stored[SettingKeys.TabsCard.name] = "pending"
        val viewModel = viewModel()
        advanceUntilIdle()
        assertTrue(viewModel.tabsCardVisible.value)

        viewModel.dismissTabsCard()
        advanceUntilIdle()

        assertFalse(viewModel.tabsCardVisible.value)
        assertEquals("dismissed", settings.stored[SettingKeys.TabsCard.name])
    }

    @Test
    fun noTabsCardWithoutAStoredState() = run {
        val viewModel = viewModel()
        advanceUntilIdle()

        assertFalse(viewModel.tabsCardVisible.value)
    }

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
    fun aRestoredReaderStillScrollsToASelectedVerse() = run {
        val savedState = SavedStateHandle()
        val before = viewModel(savedState = savedState)
        advanceUntilIdle()

        val after = viewModel(savedState = savedState)
        // Selected before the restored chapter has loaded, and again on the same chapter.
        after.open(ChapterRef(1, 1), verse = 2)
        advanceUntilIdle()

        assertTrue(loaded(after).requestId > loaded(before).requestId)
        assertEquals(2, loaded(after).scrollToVerse)
    }

    @Test
    fun requestingAnAvailablePassageOpensItAtTheVerse() = run {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.request(book = 2, chapter = 3, verse = 2)
        advanceUntilIdle()

        assertEquals(ChapterRef(2, 3), shown(viewModel))
        assertEquals(2, loaded(viewModel).scrollToVerse)
        assertNull(withTimeoutOrNull(1) { viewModel.openPicker.first() })
    }

    @Test
    fun requestingAMissingBookKeepsThePositionAndOpensThePicker() = run {
        val matthew = bookInfo(40, chapterCount = 28, name = "Mateo")
        val source = FakeReadingRepository(fakeVersion("rv_1858", listOf(matthew)))
        val savedState = SavedStateHandle()
        val viewModel = viewModel(source, savedState)
        advanceUntilIdle()

        viewModel.request(book = 19, chapter = 23, verse = null)
        advanceUntilIdle()

        viewModel.openPicker.first()
        assertEquals(ChapterRef(40, 1), shown(viewModel))
        assertEquals(40, savedState.get<Int>("book"))
        val entry = checkNotNull(viewModel.pickerEntry)
        val notAvailable = checkNotNull(entry.notAvailable)
        assertTrue(notAvailable.availability is PassageAvailability.BookMissing)
        assertEquals("Mateo 1", notAvailable.currentLabel)
        assertEquals(ChapterRef(40, 1), entry.current)

        viewModel.closePicker()

        assertNull(checkNotNull(viewModel.pickerEntry).notAvailable)
    }

    @Test
    fun aFailedRequestShowsTheErrorAndKeepsThePosition() = run {
        val savedState = SavedStateHandle()
        val viewModel = viewModel(savedState = savedState)
        advanceUntilIdle()

        repository.failWith = DomainException(ErrorCode.TIMEOUT, "slow")
        viewModel.request(book = 2, chapter = 3, verse = null)
        advanceUntilIdle()

        assertEquals(ReaderUiState.Error("Génesis 1", ErrorCode.TIMEOUT), viewModel.state.value)
        assertEquals(1, savedState.get<Int>("book"))

        repository.failWith = null
        viewModel.retry()
        advanceUntilIdle()

        assertEquals(ChapterRef(1, 1), shown(viewModel))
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

    private fun place(
        book: Int,
        chapter: Int,
        verse: Int? = null,
        versionCode: String = "rvg_2004"
    ) = ReadingPlace(versionCode, ChapterRef(book, chapter), verse)

    @Test
    fun aColdStartOpensTheChapterWhereTheLastSessionStopped() = run {
        progressRepository.position = place(2, 3)
        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(ChapterRef(2, 3), shown(viewModel))
    }

    @Test
    fun theFirstChapterIsNeverShownBeforeTheSavedOneIsRestored() = run {
        progressRepository.position = place(2, 3)
        val states = mutableListOf<ReaderUiState>()
        val viewModel = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.toList(states)
        }
        advanceUntilIdle()

        assertTrue(states.first() is ReaderUiState.Loading)
        val chapters = states.filterIsInstance<ReaderUiState.Loaded>().map { it.chapter.number }
        assertEquals(listOf(3), chapters)
    }

    @Test
    fun theSavedStateWinsOverTheStoredPosition() = run {
        progressRepository.position = place(2, 3)
        val viewModel = viewModel(savedState = SavedStateHandle(mapOf("book" to 1, "chapter" to 4)))
        advanceUntilIdle()

        assertEquals(ChapterRef(1, 4), shown(viewModel))
    }

    @Test
    fun aStoredChapterThatTheVersionLacksOpensTheFirstChapter() = run {
        progressRepository.position = place(19, 23)
        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(ChapterRef(1, 1), shown(viewModel))
    }

    @Test
    fun everyShownChapterIsRecordedWithItsVerse() = run {
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.next()
        advanceUntilIdle()
        viewModel.open(ChapterRef(2, 5), verse = 2)
        advanceUntilIdle()

        assertEquals(
            listOf(place(1, 1), place(1, 2), place(2, 5, verse = 2)),
            progressRepository.recorded.map { it.place }
        )
    }

    @Test
    fun aFailedLoadRecordsNothing() = run {
        val viewModel = viewModel()
        viewModel.open(ChapterRef(1, 99))
        advanceUntilIdle()

        assertTrue(progressRepository.recorded.isEmpty())
    }

    @Test
    fun leavingRecordsTheShownChapterAgain() = run {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.onLeave()
        advanceUntilIdle()

        assertEquals(listOf(place(1, 1), place(1, 1)), progressRepository.recorded.map { it.place })
    }

    @Test
    fun leavingBeforeAChapterIsShownRecordsNothing() = run {
        val viewModel = viewModel()

        // The first chapter has not loaded yet: the scheduler has not run.
        viewModel.onLeave()

        assertTrue(viewModel.state.value is ReaderUiState.Loading)
        assertTrue(progressRepository.recorded.isEmpty())
    }

    @Test
    fun aFailedRecordDoesNotChangeWhatIsShown() = run {
        progressRepository.failWrites = true
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.next()
        advanceUntilIdle()
        viewModel.onLeave()
        advanceUntilIdle()

        assertEquals(ChapterRef(1, 2), shown(viewModel))
    }

    private fun twoVersions(): FakeReadingRepository = FakeReadingRepository(
        fakeVersion(
            "rvg_2004",
            listOf(
                bookInfo(1, chapterCount = 3, name = "Génesis"),
                bookInfo(43, chapterCount = 21, name = "Juan")
            )
        ),
        fakeVersion(
            "rv_1909",
            listOf(
                bookInfo(1, chapterCount = 3, name = "Génesis"),
                bookInfo(43, chapterCount = 5, name = "Juan")
            ),
            versesPerChapter = 2
        )
    )

    @Test
    fun theChosenVersionOpensTheReader() = run {
        active.select("rv_1909")

        val viewModel = viewModel(twoVersions())
        advanceUntilIdle()

        assertEquals("rv_1909", loaded(viewModel).chapter.version.code)
    }

    @Test
    fun choosingAnotherVersionReloadsTheSamePassage() = run {
        val source = twoVersions()
        val viewModel = viewModel(source)
        advanceUntilIdle()
        viewModel.open(ChapterRef(43, 3))
        advanceUntilIdle()

        active.select("rv_1909")
        advanceUntilIdle()

        assertEquals("rv_1909", loaded(viewModel).chapter.version.code)
        assertEquals(ChapterRef(43, 3), shown(viewModel))
        val saved = progressRepository.recorded.last().place
        assertEquals(place(43, 3, versionCode = "rv_1909"), saved)
    }

    @Test
    fun choosingAnotherVersionKeepsTheVerse() = run {
        val source = twoVersions()
        val viewModel = viewModel(source)
        advanceUntilIdle()
        viewModel.open(ChapterRef(43, 3), verse = 2)
        advanceUntilIdle()

        active.select("rv_1909")
        advanceUntilIdle()

        assertEquals(2, loaded(viewModel).scrollToVerse)
    }

    @Test
    fun aVerseTheNewVersionLacksIsDropped() = run {
        val source = twoVersions()
        val viewModel = viewModel(source)
        advanceUntilIdle()
        viewModel.open(ChapterRef(43, 3), verse = 3)
        advanceUntilIdle()

        active.select("rv_1909")
        advanceUntilIdle()

        assertEquals(ChapterRef(43, 3), shown(viewModel))
        assertNull(loaded(viewModel).scrollToVerse)
    }

    @Test
    fun choosingTheShownVersionDoesNotReload() = run {
        val source = twoVersions()
        val viewModel = viewModel(source)
        advanceUntilIdle()
        val calls = source.calls

        active.select("rvg_2004")
        advanceUntilIdle()

        assertEquals(calls, source.calls)
        assertEquals("rvg_2004", loaded(viewModel).chapter.version.code)
    }

    @Test
    fun aPassageTheNewVersionLacksOpensItsFirstChapter() = run {
        val source = FakeReadingRepository(
            fakeVersion("rvg_2004", listOf(bookInfo(1, chapterCount = 3, name = "Génesis"))),
            fakeVersion("rv_1858", listOf(bookInfo(40, chapterCount = 4, name = "Mateo")))
        )
        val viewModel = viewModel(source)
        advanceUntilIdle()
        viewModel.open(ChapterRef(1, 2))
        advanceUntilIdle()

        active.select("rv_1858")
        advanceUntilIdle()

        assertEquals("rv_1858", loaded(viewModel).chapter.version.code)
        assertEquals(ChapterRef(40, 1), shown(viewModel))
        assertNull(loaded(viewModel).scrollToVerse)
    }

    @Test
    fun aSwitchToTheNewTestamentOnlyVersionOpensMateoOne() = run {
        val source = FakeReadingRepository(
            fakeVersion("rvg_2004", listOf(bookInfo(1, chapterCount = 3, name = "Génesis"))),
            fakeVersion("rv_1858", listOf(bookInfo(40, chapterCount = 4, name = "Mateo")))
        )
        val viewModel = viewModel(source)
        advanceUntilIdle()
        viewModel.open(ChapterRef(1, 2), verse = 2)
        advanceUntilIdle()

        active.select("rv_1858")
        advanceUntilIdle()

        val state = loaded(viewModel)
        assertEquals("rv_1858", state.chapter.version.code)
        assertEquals(ChapterRef(40, 1), shown(viewModel))
        assertNull(state.scrollToVerse)
    }
}
