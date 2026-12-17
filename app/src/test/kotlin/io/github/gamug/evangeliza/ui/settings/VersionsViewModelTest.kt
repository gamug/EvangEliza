package io.github.gamug.evangeliza.ui.settings

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.ReadingPlace
import io.github.gamug.evangeliza.domain.reading.ReadingProgress
import io.github.gamug.evangeliza.domain.settings.ActiveVersion
import io.github.gamug.evangeliza.domain.versions.VersionRepository
import io.github.gamug.evangeliza.testing.FakeReadingProgressRepository
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.MainDispatcherRule
import io.github.gamug.evangeliza.testing.RecordingLogSink
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VersionsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settings = FakeSettingsRepository()
    private val sink = RecordingLogSink()
    private val logger = RedactingLogger(sink)
    private val active = ActiveVersion(settings, logger)
    private val progressRepository = FakeReadingProgressRepository()
    private val progress = ReadingProgress(progressRepository, logger)
    private val repository = FakeReadingRepository(
        fakeVersion("rvg_2004", listOf(bookInfo(1, 2))),
        fakeVersion("rv_1909", listOf(bookInfo(1, 2))),
        fakeVersion("rv_1858", listOf(bookInfo(40, 2)))
    )

    private fun TestScope.viewModel(
        versions: VersionRepository = repository,
        timingOn: Boolean = false
    ): VersionsViewModel = VersionsViewModel(
        useCases = VersionsUseCases(repository, versions, active, progress, logger),
        timing = SwitchTiming(timingOn, logger),
        timeSource = testScheduler.timeSource
    )

    private fun TestScope.collectNotices(viewModel: VersionsViewModel): List<VersionNotice> {
        val notices = mutableListOf<VersionNotice>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.notices.collect { notices.add(it) }
        }
        return notices
    }

    @Test
    fun loadsTheVersionsInCatalogOrderWithTheFirstActive() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(listOf("rvg_2004", "rv_1909", "rv_1858"), state.versions.map { it.info.code })
        assertEquals("rvg_2004", state.activeCode)
        assertNull(state.loadingCode)
        assertFalse(state.listFailed)
    }

    @Test
    fun theSavedChoiceIsTheActiveOne() = runTest {
        settings.stored["reading.version"] = "rv_1909"
        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals("rv_1909", viewModel.state.value.activeCode)
    }

    @Test
    fun noSpinnerBeforeTheMomentAndASpinnerAfterIt() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        repository.delayMillis = 1_000L

        viewModel.select("rv_1909")
        runCurrent()
        advanceTimeBy(299L)
        assertEquals("rv_1909", viewModel.state.value.loadingCode)
        assertFalse(viewModel.state.value.showSpinner)

        advanceTimeBy(1L)
        runCurrent()
        assertTrue(viewModel.state.value.showSpinner)

        advanceUntilIdle()
        assertFalse(viewModel.state.value.showSpinner)
        assertNull(viewModel.state.value.loadingCode)
    }

    @Test
    fun aFastSwitchNeverShowsTheSpinner() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        val seen = mutableListOf<Boolean>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.state.collect { seen.add(it.showSpinner) }
        }

        viewModel.select("rv_1909")
        advanceUntilIdle()

        assertFalse(seen.any { it })
    }

    @Test
    fun tapsAreIgnoredWhileASwitchRunsAndOnTheActiveRow() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        repository.delayMillis = 1_000L

        viewModel.select("rvg_2004")
        runCurrent()
        assertNull(viewModel.state.value.loadingCode)

        viewModel.select("rv_1909")
        viewModel.select("rv_1858")
        advanceUntilIdle()

        assertEquals("rv_1909", viewModel.state.value.activeCode)
        assertEquals("rv_1909", settings.stored["reading.version"])
        assertEquals(1, settings.writes)
    }

    @Test
    fun aSwitchSavesTheVersionAndSaysSo() = runTest {
        val viewModel = viewModel()
        val notices = collectNotices(viewModel)
        advanceUntilIdle()

        viewModel.select("rv_1909")
        advanceUntilIdle()

        assertEquals("rv_1909", viewModel.state.value.activeCode)
        assertEquals("rv_1909", settings.stored["reading.version"])
        assertEquals(listOf(VersionNotice.Switched("Reina Valera 1909")), notices)
    }

    @Test
    fun aFailedSwitchKeepsTheActiveVersionAndRetryRepeatsIt() = runTest {
        val viewModel = viewModel()
        val notices = collectNotices(viewModel)
        advanceUntilIdle()
        settings.failWrites = true

        viewModel.select("rv_1909")
        advanceUntilIdle()

        assertEquals("rvg_2004", viewModel.state.value.activeCode)
        assertNull(viewModel.state.value.loadingCode)
        assertEquals(listOf<VersionNotice>(VersionNotice.Failed), notices)

        settings.failWrites = false
        viewModel.retry()
        advanceUntilIdle()

        assertEquals("rv_1909", viewModel.state.value.activeCode)
        assertEquals(
            listOf(VersionNotice.Failed, VersionNotice.Switched("Reina Valera 1909")),
            notices
        )
    }

    @Test
    fun aLaterSavedSwitchCancelsTheOldRetry() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        settings.failWrites = true
        viewModel.select("rv_1909")
        advanceUntilIdle()
        settings.failWrites = false
        viewModel.select("rv_1858")
        advanceUntilIdle()
        viewModel.confirm()
        advanceUntilIdle()
        val writes = settings.writes

        viewModel.retry()
        advanceUntilIdle()

        assertEquals("rv_1858", viewModel.state.value.activeCode)
        assertEquals(writes, settings.writes)
    }

    @Test
    fun retryWithoutAFailureDoesNothing() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.retry()
        advanceUntilIdle()

        assertNull(viewModel.state.value.loadingCode)
        assertEquals(0, settings.writes)
    }

    @Test
    fun aListThatCannotBeReadSetsTheFailureAndReloadRecovers() = runTest {
        repository.failWith = DomainException(ErrorCode.STORAGE, "read failed")
        val viewModel = viewModel()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.listFailed)
        assertTrue(viewModel.state.value.versions.isEmpty())
        assertTrue(sink.entries.any { it.level == LogLevel.ERROR && "code=STORAGE" in it.text })

        repository.failWith = null
        viewModel.reload()
        advanceUntilIdle()

        assertFalse(viewModel.state.value.listFailed)
        assertEquals(3, viewModel.state.value.versions.size)
    }

    @Test
    fun theElapsedTimeIsLoggedOnlyWhenTimingIsOn() = runTest {
        val on = viewModel(timingOn = true)
        advanceUntilIdle()
        repository.delayMillis = 500L

        on.select("rv_1909")
        advanceUntilIdle()

        val entry = sink.entries.single { it.tag == "VersionSwitch" }
        assertEquals(LogLevel.DEBUG, entry.level)
        assertTrue("version=rv_1909" in entry.text)
        assertTrue("elapsed_ms=1000" in entry.text)
    }

    @Test
    fun noTimingEntryWhenTimingIsOff() = runTest {
        val viewModel = viewModel(timingOn = false)
        advanceUntilIdle()

        viewModel.select("rv_1909")
        advanceUntilIdle()

        assertTrue(sink.entries.none { it.tag == "VersionSwitch" })
    }

    private fun place(book: Int, chapter: Int) =
        ReadingPlace("rvg_2004", ChapterRef(book, chapter), null)

    @Test
    fun aNewTestamentVersionOpensTheDialogAndSwitchesOnlyOnConfirm() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.select("rv_1858")
        advanceUntilIdle()

        assertEquals(NewTestamentDialog("rv_1858", moves = false), viewModel.state.value.dialog)
        assertEquals("rvg_2004", viewModel.state.value.activeCode)
        assertEquals(0, settings.writes)

        viewModel.confirm()
        advanceUntilIdle()

        assertNull(viewModel.state.value.dialog)
        assertEquals("rv_1858", viewModel.state.value.activeCode)
        assertEquals("rv_1858", settings.stored["reading.version"])
    }

    @Test
    fun theDialogSaysTheReadingMovesWhenTheSavedChapterIsMissing() = runTest {
        progressRepository.position = place(1, 1)
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.select("rv_1858")
        advanceUntilIdle()

        assertEquals(NewTestamentDialog("rv_1858", moves = true), viewModel.state.value.dialog)
    }

    @Test
    fun theDialogDoesNotSayItMovesWhenTheSavedChapterExists() = runTest {
        progressRepository.position = place(40, 1)
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.select("rv_1858")
        advanceUntilIdle()

        assertEquals(NewTestamentDialog("rv_1858", moves = false), viewModel.state.value.dialog)
    }

    @Test
    fun dismissingTheDialogKeepsTheVersion() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.select("rv_1858")
        advanceUntilIdle()

        viewModel.dismissDialog()
        advanceUntilIdle()

        assertNull(viewModel.state.value.dialog)
        assertEquals("rvg_2004", viewModel.state.value.activeCode)
        assertNull(viewModel.state.value.loadingCode)
        assertEquals(0, settings.writes)
    }

    @Test
    fun aFullVersionSwitchesWithoutADialog() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.select("rv_1909")
        advanceUntilIdle()

        assertNull(viewModel.state.value.dialog)
        assertEquals("rv_1909", viewModel.state.value.activeCode)
    }

    @Test
    fun confirmWithoutADialogDoesNothing() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.confirm()
        advanceUntilIdle()

        assertEquals(0, settings.writes)
        assertEquals("rvg_2004", viewModel.state.value.activeCode)
    }

    @Test
    fun tapsAreIgnoredWhileTheDialogIsOpen() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()
        viewModel.select("rv_1858")
        advanceUntilIdle()

        viewModel.select("rv_1909")
        advanceUntilIdle()

        assertEquals("rv_1858", viewModel.state.value.dialog?.code)
        assertEquals(0, settings.writes)
    }
}
