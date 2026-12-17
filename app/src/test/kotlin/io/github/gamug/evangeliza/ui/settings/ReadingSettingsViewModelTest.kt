package io.github.gamug.evangeliza.ui.settings

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.reading.GetPreviewPassage
import io.github.gamug.evangeliza.domain.reading.ResolveReadingVersion
import io.github.gamug.evangeliza.domain.settings.ActiveVersion
import io.github.gamug.evangeliza.domain.settings.ReadingFontStep
import io.github.gamug.evangeliza.domain.settings.ReadingLineSpacing
import io.github.gamug.evangeliza.domain.settings.ReadingPreferences
import io.github.gamug.evangeliza.domain.settings.ReadingStyle
import io.github.gamug.evangeliza.domain.settings.ReadingTheme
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
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReadingSettingsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val settings = FakeSettingsRepository()
    private val preferences = ReadingPreferences(settings, RedactingLogger(RecordingLogSink()))
    private val active = ActiveVersion(settings, RedactingLogger(RecordingLogSink()))
    private val repository = FakeReadingRepository(
        fakeVersion("rvg_2004", listOf(bookInfo(1, 2, "Alfa")))
    )

    private suspend fun viewModel(): ReadingSettingsViewModel {
        preferences.load()
        val getPreview = GetPreviewPassage(repository, ResolveReadingVersion(repository, active))
        return ReadingSettingsViewModel(preferences, getPreview)
    }

    private fun TestScope.countFailures(viewModel: ReadingSettingsViewModel): IntArray {
        val count = intArrayOf(0)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.saveFailed.collect { count[0]++ }
        }
        return count
    }

    @Test
    fun startsWithTheLoadedStyleAndThePreview() = runTest {
        settings.stored["reading.theme"] = "dark"
        val viewModel = viewModel()
        advanceUntilIdle()

        assertEquals(ReadingTheme.DARK, viewModel.style.value.theme)
        assertEquals("Alfa 1:1-2", viewModel.preview.value?.reference)
    }

    @Test
    fun aPreviewThatCannotBeReadHidesTheCard() = runTest {
        repository.failWith = DomainException(ErrorCode.STORAGE, "read failed")
        val viewModel = viewModel()
        advanceUntilIdle()

        assertNull(viewModel.preview.value)
    }

    @Test
    fun choicesAreSavedAndShown() = runTest {
        val viewModel = viewModel()

        viewModel.chooseTheme(ReadingTheme.SEPIA)
        viewModel.chooseSpacing(ReadingLineSpacing.WIDE)
        viewModel.larger()
        advanceUntilIdle()

        assertEquals(
            ReadingStyle(ReadingTheme.SEPIA, ReadingFontStep.SP22, ReadingLineSpacing.WIDE),
            viewModel.style.value
        )
        assertEquals("sepia", settings.stored["reading.theme"])
        assertEquals("22", settings.stored["reading.font_size"])
        assertEquals("wide", settings.stored["reading.line_spacing"])
    }

    @Test
    fun smallerStepsDownUntilTheEnd() = runTest {
        val viewModel = viewModel()

        repeat(ReadingFontStep.COUNT + 2) {
            viewModel.smaller()
            advanceUntilIdle()
        }

        assertEquals(ReadingFontStep.SP14, viewModel.style.value.fontStep)
        assertEquals(3, settings.writes)
    }

    @Test
    fun largerStopsAtTheLargestStep() = runTest {
        val viewModel = viewModel()

        repeat(ReadingFontStep.COUNT + 2) {
            viewModel.larger()
            advanceUntilIdle()
        }

        assertEquals(ReadingFontStep.SP30, viewModel.style.value.fontStep)
        assertEquals(3, settings.writes)
    }

    @Test
    fun aFailedWriteKeepsTheOldValueAndReportsOnce() = runTest {
        val viewModel = viewModel()
        val failures = countFailures(viewModel)
        settings.failWrites = true

        viewModel.chooseTheme(ReadingTheme.DARK)
        advanceUntilIdle()

        assertEquals(ReadingTheme.LIGHT, viewModel.style.value.theme)
        assertEquals(1, failures[0])
    }

    @Test
    fun retryAppliesTheChoiceThatFailed() = runTest {
        val viewModel = viewModel()
        val failures = countFailures(viewModel)
        settings.failWrites = true
        viewModel.chooseTheme(ReadingTheme.DARK)
        advanceUntilIdle()

        settings.failWrites = false
        viewModel.retry()
        advanceUntilIdle()

        assertEquals(ReadingTheme.DARK, viewModel.style.value.theme)
        assertEquals("dark", settings.stored["reading.theme"])
        assertEquals(1, failures[0])
    }

    @Test
    fun retryThatFailsAgainReportsAgain() = runTest {
        val viewModel = viewModel()
        val failures = countFailures(viewModel)
        settings.failWrites = true
        viewModel.chooseSpacing(ReadingLineSpacing.TIGHT)
        advanceUntilIdle()

        viewModel.retry()
        advanceUntilIdle()

        assertEquals(2, failures[0])
        assertEquals(ReadingLineSpacing.NORMAL, viewModel.style.value.lineSpacing)
    }

    @Test
    fun retryDoesNothingWhenNothingFailed() = runTest {
        val viewModel = viewModel()
        viewModel.chooseTheme(ReadingTheme.DARK)
        advanceUntilIdle()

        viewModel.retry()
        advanceUntilIdle()

        assertEquals(1, settings.writes)
    }

    @Test
    fun aSavedChoiceIsNotRetriedLater() = runTest {
        val viewModel = viewModel()
        settings.failWrites = true
        viewModel.chooseTheme(ReadingTheme.DARK)
        advanceUntilIdle()
        settings.failWrites = false
        viewModel.chooseTheme(ReadingTheme.SEPIA)
        advanceUntilIdle()
        val writes = settings.writes

        viewModel.retry()
        advanceUntilIdle()

        assertEquals(writes, settings.writes)
        assertEquals(ReadingTheme.SEPIA, viewModel.style.value.theme)
        assertNotNull(viewModel.style.value)
    }

    @Test
    fun aSavedChoiceOfAnotherSettingKeepsTheFailedOneForRetry() = runTest {
        val viewModel = viewModel()
        settings.failWrites = true
        viewModel.chooseTheme(ReadingTheme.DARK)
        advanceUntilIdle()
        settings.failWrites = false
        viewModel.chooseSpacing(ReadingLineSpacing.WIDE)
        advanceUntilIdle()

        viewModel.retry()
        advanceUntilIdle()

        assertEquals(ReadingTheme.DARK, viewModel.style.value.theme)
        assertEquals("dark", settings.stored["reading.theme"])
        assertEquals(ReadingLineSpacing.WIDE, viewModel.style.value.lineSpacing)
    }
}
