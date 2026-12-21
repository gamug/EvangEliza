package io.github.gamug.evangeliza.ui.picker

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.GetBooks
import io.github.gamug.evangeliza.domain.reading.GetChapterCount
import io.github.gamug.evangeliza.domain.reading.GetVerseCount
import io.github.gamug.evangeliza.domain.reading.PassageAvailability
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.MainDispatcherRule
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import io.github.gamug.evangeliza.testing.versionInfo
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PickerViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val genesis = bookInfo(1, chapterCount = 50, name = "Génesis")
    private val john = bookInfo(43, chapterCount = 21, name = "Juan")
    private val matthew = bookInfo(40, chapterCount = 28, name = "Mateo")
    private val repository = FakeReadingRepository(
        fakeVersion("rvg_2004", listOf(genesis, john), versesPerChapter = 4),
        fakeVersion("rv_1858", listOf(matthew))
    )

    private fun viewModel(
        code: String = "rvg_2004",
        current: ChapterRef = ChapterRef(1, 1),
        notAvailable: NotAvailable? = null
    ) = PickerViewModel(
        getBooks = GetBooks(repository),
        getChapterCount = GetChapterCount(repository),
        getVerseCount = GetVerseCount(repository),
        entry = PickerEntry(versionInfo(code), current, notAvailable)
    )

    private fun run(block: suspend TestScope.() -> Unit) =
        runTest(mainDispatcherRule.testDispatcher) { block() }

    private fun TestScope.atVerses(viewModel: PickerViewModel) {
        advanceUntilIdle()
        viewModel.selectBook(john)
        advanceUntilIdle()
        viewModel.selectChapter(3)
        advanceUntilIdle()
    }

    @Test
    fun startsOnTheBooksOfTheVersion() = run {
        val viewModel = viewModel()
        assertTrue(viewModel.state.value.loading)

        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals(PickerStep.Books, state.step)
        assertEquals(listOf(genesis, john), state.books)
        assertEquals(1, state.currentBook)
        assertFalse(state.ntOnlyNote)
        assertNull(state.banner)
    }

    @Test
    fun goesFromBookToChapterToVerseAndBackStepByStep() = run {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.selectBook(john)
        advanceUntilIdle()
        assertEquals(PickerStep.Chapters(john), viewModel.state.value.step)
        assertEquals(21, viewModel.state.value.chapterCount)

        viewModel.selectChapter(3)
        advanceUntilIdle()
        assertEquals(PickerStep.Verses(john, 3, 4), viewModel.state.value.step)

        assertEquals(PickerBack.Moved, viewModel.back())
        assertEquals(PickerStep.Chapters(john), viewModel.state.value.step)
        assertEquals(PickerBack.Moved, viewModel.back())
        assertEquals(PickerStep.Books, viewModel.state.value.step)
        assertEquals(PickerBack.Close, viewModel.back())
    }

    @Test
    fun theWholeChapterOrOneVerseCanBeChosen() = run {
        val viewModel = viewModel()
        assertNull(viewModel.choose(verse = null))

        atVerses(viewModel)

        assertEquals(PickerChoice(ChapterRef(43, 3), null), viewModel.choose(verse = null))
        assertEquals(PickerChoice(ChapterRef(43, 3), 2), viewModel.choose(verse = 2))
    }

    @Test
    fun aNewTestamentVersionListsItsBooksWithTheNote() = run {
        val viewModel = viewModel("rv_1858", ChapterRef(40, 1))
        advanceUntilIdle()

        assertEquals(listOf(matthew), viewModel.state.value.books)
        assertTrue(viewModel.state.value.ntOnlyNote)
    }

    @Test
    fun aMissingBookShowsItsMessageOnTheBooksUntilTheFirstPick() = run {
        val missing = PassageAvailability.BookMissing(19, "Salmos", 23, listOf(matthew))
        val viewModel =
            viewModel("rv_1858", ChapterRef(40, 1), NotAvailable(missing, "Mateo 1"))
        advanceUntilIdle()

        assertEquals(PickerStep.Books, viewModel.state.value.step)
        assertEquals(
            PickerBanner.BookMissing("Reina Valera 1858", "Salmos", 19, 23, "Mateo 1"),
            viewModel.state.value.banner
        )
        assertEquals(PickerBack.Close, viewModel.back())

        viewModel.selectBook(matthew)
        advanceUntilIdle()

        assertNull(viewModel.state.value.banner)
        assertEquals(PickerBack.Moved, viewModel.back())
    }

    @Test
    fun aMissingChapterOpensOnTheChaptersOfItsBook() = run {
        val missing = PassageAvailability.ChapterMissing(john, 22)
        val viewModel = viewModel(notAvailable = NotAvailable(missing, "Génesis 1"))
        advanceUntilIdle()

        assertEquals(PickerStep.Chapters(john), viewModel.state.value.step)
        assertEquals(21, viewModel.state.value.chapterCount)
        assertEquals(
            PickerBanner.ChapterMissing("Reina Valera Gómez 2004", "Juan", 22, 21, "Génesis 1"),
            viewModel.state.value.banner
        )
        // The S-05 message is left by closing, not by going back a step.
        assertEquals(PickerBack.Close, viewModel.back())

        viewModel.selectChapter(3)
        advanceUntilIdle()

        assertNull(viewModel.state.value.banner)
    }

    @Test
    fun aFailedBookListIsLoadedAgainOnRetry() = run {
        repository.failWith = DomainException(ErrorCode.TIMEOUT, "slow")
        val viewModel = viewModel()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.error)
        assertEquals(PickerBack.Close, viewModel.back())

        repository.failWith = null
        viewModel.retry()
        advanceUntilIdle()

        assertFalse(viewModel.state.value.error)
        assertEquals(listOf(genesis, john), viewModel.state.value.books)
    }
}
