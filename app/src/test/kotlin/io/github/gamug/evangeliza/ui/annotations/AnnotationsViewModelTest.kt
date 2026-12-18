package io.github.gamug.evangeliza.ui.annotations

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.annotations.GetAnnotationList
import io.github.gamug.evangeliza.domain.annotations.ListAnnotations
import io.github.gamug.evangeliza.domain.annotations.StoredBookmark
import io.github.gamug.evangeliza.domain.reading.ResolveReadingVersion
import io.github.gamug.evangeliza.domain.settings.ActiveVersion
import io.github.gamug.evangeliza.testing.FakeAnnotationRepositories
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.MainDispatcherRule
import io.github.gamug.evangeliza.testing.RecordingLogSink
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AnnotationsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeReadingRepository(
        fakeVersion("rvg_2004", listOf(bookInfo(1, chapterCount = 3, name = "Libro inventado")))
    )
    private val fake = FakeAnnotationRepositories()
    private val active = ActiveVersion(
        FakeSettingsRepository(),
        RedactingLogger(RecordingLogSink())
    )

    private fun viewModel() = AnnotationsViewModel(
        resolveVersion = ResolveReadingVersion(repository, active),
        getList = GetAnnotationList(
            ListAnnotations(fake.bookmarks, fake.notes, repository),
            repository
        )
    )

    private fun bookmark(verse: Int) {
        fake.storedBookmarks = fake.storedBookmarks + StoredBookmark(VerseId(1, 1, verse), 1)
    }

    @Test
    fun startsLoading() {
        assertEquals(AnnotationsUiState.Loading, viewModel().state.value)
    }

    @Test
    fun anEmptyListIsEmpty() = runTest {
        val viewModel = viewModel()

        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(AnnotationsUiState.Empty, viewModel.state.value)
    }

    @Test
    fun loadedHasTheVersionNameAndItems() = runTest {
        bookmark(2)
        val viewModel = viewModel()

        viewModel.refresh()
        advanceUntilIdle()

        val loaded = viewModel.state.value as AnnotationsUiState.Loaded
        assertTrue(loaded.versionName.isNotEmpty())
        assertEquals("Libro inventado", loaded.items.single().bookName)
    }

    @Test
    fun aFailedReadIsErrorAndRefreshRetries() = runTest {
        bookmark(1)
        repository.failWith = DomainException(ErrorCode.STORAGE, "read failed")
        val viewModel = viewModel()

        viewModel.refresh()
        advanceUntilIdle()
        assertEquals(AnnotationsUiState.Error, viewModel.state.value)

        repository.failWith = null
        viewModel.refresh()
        advanceUntilIdle()
        assertTrue(viewModel.state.value is AnnotationsUiState.Loaded)
    }
}
