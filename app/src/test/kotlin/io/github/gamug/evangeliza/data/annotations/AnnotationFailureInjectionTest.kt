package io.github.gamug.evangeliza.data.annotations

import androidx.room.useWriterConnection
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.data.db.DatabaseFactory
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.annotations.AnnotationWrites
import io.github.gamug.evangeliza.domain.annotations.ExactWords
import io.github.gamug.evangeliza.domain.annotations.HighlightChanges
import io.github.gamug.evangeliza.domain.annotations.HighlightColor
import io.github.gamug.evangeliza.domain.annotations.HighlightDraft
import io.github.gamug.evangeliza.domain.annotations.NoteDraft
import io.github.gamug.evangeliza.domain.annotations.Notes
import io.github.gamug.evangeliza.domain.annotations.SaveResult
import io.github.gamug.evangeliza.domain.annotations.Stamps
import io.github.gamug.evangeliza.domain.annotations.StoredHighlight
import io.github.gamug.evangeliza.domain.annotations.TextPoint
import io.github.gamug.evangeliza.domain.annotations.VerseRange
import io.github.gamug.evangeliza.domain.annotations.chapter
import io.github.gamug.evangeliza.domain.annotations.span
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.testing.RecordingLogSink
import io.github.gamug.evangeliza.testing.capAtCurrentSize
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** A write that fails part way leaves nothing behind (FR-012). */
@RunWith(RobolectricTestRunner::class)
class AnnotationFailureInjectionTest {
    private val database = DatabaseFactory.inMemory(RuntimeEnvironment.getApplication())
    private val bookmarks = RoomBookmarkRepository(database)
    private val highlights = RoomHighlightRepository(database)
    private val notes = RoomNoteRepository(database)
    private val ref = ChapterRef(1, 1)
    private val verses = VerseRange(VerseId(1, 1, 1), VerseId(1, 1, 1))
    private val words = ExactWords("rvg_2004", TextPoint(1, 0), TextPoint(1, 4), "huella")

    @After
    fun closeDatabase() {
        database.close()
    }

    private fun draft(body: String = "Nota inventada") =
        NoteDraft(verses, body, words, HighlightColor.YELLOW)

    private fun highlight(color: HighlightColor, at: Long) = StoredHighlight(
        0,
        HighlightDraft(verses, words, color, noteId = null),
        Stamps(at, at)
    )

    private suspend fun execute(sql: String) {
        database.useWriterConnection { connection ->
            connection.usePrepared(sql) { it.step() }
        }
    }

    private suspend fun failInsertsInto(table: String, condition: String = "") = execute(
        "CREATE TRIGGER injected BEFORE INSERT ON $table $condition " +
            "BEGIN SELECT RAISE(ABORT, 'injected'); END"
    )

    private suspend fun count(table: String): Long = database.useWriterConnection { connection ->
        connection.usePrepared("SELECT COUNT(*) FROM $table") {
            it.step()
            it.getLong(0)
        }
    }

    private fun failure(block: suspend () -> Unit): ErrorCode =
        assertThrows(DomainException::class.java) { runBlocking { block() } }.code

    @Test
    fun aNoteWhoseHighlightFailsIsNotStored() = runBlocking {
        failInsertsInto("highlight")

        assertEquals(ErrorCode.DATA_DAMAGED, failure { notes.add(draft(), at = 1) })

        assertEquals(0L, count("note"))
        assertEquals(0L, count("highlight"))
    }

    @Test
    fun aFailureOnTheThirdBookmarkStoresNone() = runBlocking {
        failInsertsInto("bookmark", "WHEN NEW.verse_id = '1-1-3'")
        val ids = (1..3).map { VerseId(1, 1, it) }

        assertEquals(ErrorCode.DATA_DAMAGED, failure { bookmarks.add(ids, at = 1) })

        assertEquals(0L, count("bookmark"))
    }

    @Test
    fun highlightChangesThatFailOnTheInsertLeaveTheRowsAsTheyWere() = runBlocking {
        val seed = listOf(highlight(HighlightColor.BLUE, 1), highlight(HighlightColor.GREEN, 2))
        highlights.apply(HighlightChanges(emptySet(), emptyList(), seed))
        val before = highlights.inChapter(ref)
        val (first, second) = before
        failInsertsInto("highlight")
        val changes = HighlightChanges(
            deleteIds = setOf(first.id),
            updates = listOf(second.copy(draft = second.draft.copy(color = HighlightColor.PINK))),
            inserts = listOf(highlight(HighlightColor.YELLOW, 3))
        )

        assertEquals(ErrorCode.DATA_DAMAGED, failure { highlights.apply(changes) })

        assertEquals(before, highlights.inChapter(ref))
    }

    @Test
    fun aNoteThatDoesNotFitIsStorageFullAndNotStored() = runBlocking {
        database.capAtCurrentSize()
        val body = "palabra inventada ".repeat(11_200)

        assertEquals(ErrorCode.STORAGE_FULL, failure { notes.add(draft(body), at = 1) })

        assertEquals(0L, count("note"))
        assertEquals(0L, count("highlight"))
    }

    @Test
    fun theLogOfARealStorageFailureHoldsNoNoteOrVerseText() = runBlocking {
        failInsertsInto("highlight")
        val sink = RecordingLogSink()
        val useCase = Notes(notes, AnnotationWrites(RedactingLogger(sink)))

        val result = useCase.add(
            chapter(),
            span(TextPoint(1, 0), TextPoint(1, 8)),
            "Nota inventada"
        )

        assertEquals(SaveResult.SaveFailed(ErrorCode.DATA_DAMAGED), result)
        val text = sink.entries.single().text
        assertTrue(text.contains("operation=add_note"))
        assertFalse(text.contains("Nota inventada"))
        assertFalse(text.contains("Palabras"))
        assertFalse(text.contains("1-1-1"))
    }
}
