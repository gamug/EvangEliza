package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.testing.FakeAnnotationRepositories
import io.github.gamug.evangeliza.testing.RecordingLogSink
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val BODY = "  Nota inventada\n"

class NotesTest {
    private val sink = RecordingLogSink()
    private val fake = FakeAnnotationRepositories()
    private val notes = Notes(fake.notes, AnnotationWrites(RedactingLogger(sink)) { 7L })
    private val selection = span(point(1, 9), point(2, 8))

    @Test
    fun addStoresTheBodyVerbatimWithAYellowHighlight() = runTest {
        val result = notes.add(chapter(), selection, BODY)

        assertEquals(SaveResult.Saved(1L), result)
        val expected = NoteDraft(
            range(1, 2),
            BODY,
            words(point(1, 9), point(2, 8)),
            HighlightColor.YELLOW
        )
        assertEquals(listOf(expected to 7L), fake.addedNotes)
    }

    @Test
    fun aVerseTheSelectionOnlyTouchesIsLeftOutOfTheNote() = runTest {
        notes.add(chapter(), span(point(1, 0), point(2, 0)), BODY)
        val nothing = notes.add(chapter(), span(point(1, len(1)), point(2, 0)), BODY)

        val draft = fake.addedNotes.single().first
        assertEquals(range(1), draft.verses)
        assertEquals(point(1, len(1)), draft.highlight.end)
        assertEquals(SaveResult.SaveFailed(ErrorCode.VALIDATION), nothing)
    }

    @Test
    fun aBodyAtTheCapIsStored() = runTest {
        val result = notes.add(chapter(), selection, "a".repeat(MAX_NOTE_LENGTH))

        assertEquals(SaveResult.Saved(1L), result)
    }

    @Test
    fun invalidInputIsRejectedWithoutAWrite() = runTest {
        val results = listOf(
            notes.add(chapter(), selection, ""),
            notes.add(chapter(), selection, " \n "),
            notes.add(chapter(), selection, "a".repeat(MAX_NOTE_LENGTH + 1)),
            notes.add(chapter("rv_1909"), selection, BODY),
            notes.add(chapter(), span(point(4, 0), point(4, 1)), BODY)
        )

        results.forEach {
            assertEquals(SaveResult.SaveFailed(ErrorCode.VALIDATION), it)
        }
        assertEquals(0, fake.calls)
    }

    @Test
    fun editStoresTheBodyVerbatim() = runTest {
        val result = notes.edit(3, BODY)

        assertEquals(SaveResult.Saved(Unit), result)
        assertEquals(listOf(Triple(3L, BODY, 7L)), fake.editedNotes)
    }

    @Test
    fun editRejectsABlankOrTooLongBody() = runTest {
        val results = listOf(notes.edit(3, " "), notes.edit(3, "a".repeat(MAX_NOTE_LENGTH + 1)))

        results.forEach { assertEquals(SaveResult.SaveFailed(ErrorCode.VALIDATION), it) }
        assertEquals(0, fake.calls)
    }

    @Test
    fun editingAMissingNoteFailsButRemovingItDoesNot() = runTest {
        fake.noteExists = false

        assertEquals(SaveResult.SaveFailed(ErrorCode.DATA_DAMAGED), notes.edit(3, BODY))
        assertFalse(sink.entries.last().text.contains("Nota inventada"))
        assertEquals(SaveResult.Saved(Unit), notes.remove(3))
        assertEquals(listOf(3L), fake.removedNotes)
    }

    @Test
    fun aFailedEditOrRemovalIsReturned() = runTest {
        fake.failWith = DomainException(ErrorCode.STORAGE, "injected")

        assertEquals(SaveResult.SaveFailed(ErrorCode.STORAGE), notes.edit(3, BODY))
        assertEquals(SaveResult.SaveFailed(ErrorCode.STORAGE), notes.remove(3))
        assertTrue(sink.entries.last().text.contains("operation=remove_note"))
    }

    @Test
    fun getReturnsTheStoredNote() = runTest {
        val note = StoredNote(3, range(1), BODY, Stamps(1, 2))
        fake.storedNote = note

        assertEquals(note, notes.get(3))
    }

    @Test
    fun aFailureIsReturnedAndLoggedWithoutNoteOrVerseText() = runTest {
        val codes = listOf(ErrorCode.STORAGE_FULL, ErrorCode.STORAGE, ErrorCode.TIMEOUT)

        codes.forEach { code ->
            fake.failWith = DomainException(code, "injected")

            val result = notes.add(chapter(), selection, BODY)

            assertEquals(SaveResult.SaveFailed(code), result)
            val text = sink.entries.last().text
            assertTrue(text.contains("operation=add_note"))
            assertTrue(text.contains("code=${code.name}"))
            assertTrue(text.contains("verses=2"))
            assertFalse(text.contains("Nota inventada"))
            assertFalse(text.contains("Palabras"))
            assertFalse(text.contains(verseId(1).toString()))
        }
    }
}
