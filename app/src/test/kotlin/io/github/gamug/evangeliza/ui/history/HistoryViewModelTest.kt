package io.github.gamug.evangeliza.ui.history

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.GetReadingHistory
import io.github.gamug.evangeliza.domain.reading.ReadingPlace
import io.github.gamug.evangeliza.domain.reading.ReadingProgress
import io.github.gamug.evangeliza.domain.reading.ResolveReadingVersion
import io.github.gamug.evangeliza.domain.settings.ActiveVersion
import io.github.gamug.evangeliza.testing.FakeReadingProgressRepository
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.MainDispatcherRule
import io.github.gamug.evangeliza.testing.RecordingLogSink
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeReadingRepository(
        fakeVersion("rvg_2004", listOf(bookInfo(1, chapterCount = 3, name = "Génesis")))
    )
    private val progressRepository = FakeReadingProgressRepository()
    private val progress = ReadingProgress(
        progressRepository,
        RedactingLogger(RecordingLogSink())
    ) { NOW }
    private val active = ActiveVersion(
        FakeSettingsRepository(),
        RedactingLogger(RecordingLogSink())
    )
    private var zone: ZoneId = ZoneId.of("UTC")

    private fun viewModel() = HistoryViewModel(
        resolveVersion = ResolveReadingVersion(repository, active),
        getHistory = GetReadingHistory(repository, progress),
        clock = { NOW },
        zone = { zone }
    )

    private fun visit(chapter: Int) = runBlocking {
        progress.record(ReadingPlace("rvg_2004", ChapterRef(1, chapter), verse = null))
    }

    @Test
    fun startsLoading() {
        assertEquals(HistoryUiState.Loading, viewModel().state.value)
    }

    @Test
    fun anEmptyHistoryIsEmpty() = runTest {
        val viewModel = viewModel()

        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(HistoryUiState.Empty, viewModel.state.value)
    }

    @Test
    fun loadsTheGroupsOfTheVersionBeingRead() = runTest {
        visit(2)
        val viewModel = viewModel()

        viewModel.refresh()
        advanceUntilIdle()

        val loaded = viewModel.state.value as HistoryUiState.Loaded
        assertEquals(HistoryGroup.TODAY, loaded.sections.single().group)
        assertEquals(ChapterRef(1, 2), loaded.sections.single().entries.single().ref)
        assertEquals(zone, loaded.zone)
        assertTrue(loaded.versionName.isNotEmpty())
    }

    @Test
    fun refreshReadsTheNewVisits() = runTest {
        visit(1)
        val viewModel = viewModel()
        viewModel.refresh()
        advanceUntilIdle()

        visit(3)
        viewModel.refresh()
        advanceUntilIdle()

        val loaded = viewModel.state.value as HistoryUiState.Loaded
        assertEquals(listOf(3, 1), loaded.sections.single().entries.map { it.ref.chapter })
    }

    @Test
    fun aFailedReadIsAnErrorAndRefreshTriesAgain() = runTest {
        visit(1)
        progressRepository.failReads = true
        val viewModel = viewModel()

        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(HistoryUiState.Error, viewModel.state.value)

        progressRepository.failReads = false
        viewModel.refresh()
        advanceUntilIdle()
        assertTrue(viewModel.state.value is HistoryUiState.Loaded)
    }

    @Test
    fun aMissingVersionIsAnError() = runTest {
        repository.failWith = DomainException(ErrorCode.STORAGE, "read failed")
        val viewModel = viewModel()

        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(HistoryUiState.Error, viewModel.state.value)
    }

    private companion object {
        const val NOW = 1_800_000_000_000L
    }
}
