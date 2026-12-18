package io.github.gamug.evangeliza.ui.reader.menu

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.annotations.AnnotationWrites
import io.github.gamug.evangeliza.domain.annotations.Annotations
import io.github.gamug.evangeliza.domain.annotations.Bookmarks
import io.github.gamug.evangeliza.domain.annotations.GetChapterAnnotations
import io.github.gamug.evangeliza.domain.annotations.Highlights
import io.github.gamug.evangeliza.domain.annotations.ListAnnotations
import io.github.gamug.evangeliza.domain.annotations.Notes
import io.github.gamug.evangeliza.domain.annotations.Stamps
import io.github.gamug.evangeliza.domain.annotations.StoredNote
import io.github.gamug.evangeliza.domain.annotations.VerseRange
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.testing.FakeAnnotationRepositories
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.MainDispatcherRule
import io.github.gamug.evangeliza.testing.RecordingLogSink
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChapterMarksViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(UnconfinedTestDispatcher())

    private val fake = FakeAnnotationRepositories()
    private val chapter = markChapter()
    private val id = VerseId(1, 2, 1)
    private val failure = DomainException(ErrorCode.STORAGE_FULL, "test")

    private fun viewModel(): ChapterMarksViewModel {
        val writes = AnnotationWrites(RedactingLogger(RecordingLogSink())) { 7L }
        val reading = FakeReadingRepository()
        val annotations = Annotations(
            chapter = GetChapterAnnotations(fake.bookmarks, fake.highlights, fake.notes),
            bookmarks = Bookmarks(fake.bookmarks, writes),
            highlights = Highlights(fake.highlights, reading, writes),
            notes = Notes(fake.notes, writes),
            list = ListAnnotations(fake.bookmarks, fake.notes, reading)
        )
        return ChapterMarksViewModel(annotations)
    }

    @Test
    fun showLoadsTheMarksOfTheChapter() {
        fake.chapterBookmarks = setOf(id)
        val model = viewModel()

        model.show(chapter)

        val shown = model.marks.value
        assertEquals("rvg_2004", shown?.versionCode)
        assertEquals(ChapterRef(1, 2), shown?.ref)
        assertTrue(shown?.annotations?.of(1)?.bookmarked == true)
    }

    @Test
    fun showOfTheSameChapterDoesNotReadAgain() {
        val model = viewModel()
        model.show(chapter)
        val reads = fake.calls

        model.show(chapter.copy())

        assertEquals(reads, fake.calls)
    }

    @Test
    fun aSavedWriteReloadsBeforeTheOutcome() = runTest {
        val model = viewModel()
        model.show(chapter)
        assertFalse(model.marks.value?.annotations?.of(1)?.bookmarked == true)
        fake.chapterBookmarks = setOf(id)

        model.write(MarkWrite.AddBookmarks(listOf(id)))
        val outcome = model.outcomes.first()

        assertTrue(outcome.saved)
        assertTrue(model.marks.value?.annotations?.of(1)?.bookmarked == true)
        assertEquals(1, fake.addedBookmarks.size)
    }

    @Test
    fun aFailedWriteKeepsTheMarksAndReportsFailure() = runTest {
        fake.chapterBookmarks = setOf(id)
        val model = viewModel()
        model.show(chapter)
        val before = model.marks.value
        fake.failWith = failure

        model.write(MarkWrite.RemoveBookmarks(listOf(id)))
        val outcome = model.outcomes.first()

        assertFalse(outcome.saved)
        assertEquals(before, model.marks.value)
    }

    @Test
    fun retryRepeatsTheLastFailedWrite() = runTest {
        val model = viewModel()
        model.show(chapter)
        fake.failWith = failure
        model.write(MarkWrite.AddBookmarks(listOf(id)))
        assertFalse(model.outcomes.first().saved)
        fake.failWith = null

        model.retry()

        assertTrue(model.outcomes.first().saved)
        assertEquals(1, fake.addedBookmarks.size)
    }

    @Test
    fun retryDoesNothingWithoutAFailedWrite() {
        val model = viewModel()
        model.show(chapter)
        val calls = fake.calls

        model.retry()

        assertEquals(calls, fake.calls)
    }

    @Test
    fun aFailedReadShowsNoMarks() {
        fake.failWith = failure
        val model = viewModel()

        model.show(chapter)

        assertNull(model.marks.value)
        fake.failWith = null
        fake.chapterBookmarks = setOf(id)
        model.show(chapter)
        assertNotNull(model.marks.value)
    }

    @Test
    fun noteIsNullWhenTheReadFails() = runTest {
        val range = VerseRange(id, id)
        fake.storedNote = StoredNote(5, range, "Nota inventada", Stamps(1, 1))
        val model = viewModel()
        assertEquals("Nota inventada", model.note(5)?.body)

        fake.failWith = failure

        assertNull(model.note(5))
    }

    @Test
    fun aListRequestIsKeptUntilConsumed() {
        val model = viewModel()
        val request = ListRequest.Flash(ChapterRef(1, 2), verse = 3)

        model.requestFromList(request)

        assertEquals(request, model.listRequest.value)
        assertEquals(request, model.listRequest.value)
        model.consumeListRequest()
        assertNull(model.listRequest.value)
    }
}
