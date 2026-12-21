package io.github.gamug.evangeliza.data.annotations

import androidx.room.useWriterConnection
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.data.db.DatabaseFactory
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.annotations.AnnotationWrites
import io.github.gamug.evangeliza.domain.annotations.ExactWords
import io.github.gamug.evangeliza.domain.annotations.GetChapterAnnotations
import io.github.gamug.evangeliza.domain.annotations.HighlightChanges
import io.github.gamug.evangeliza.domain.annotations.HighlightColor
import io.github.gamug.evangeliza.domain.annotations.HighlightDraft
import io.github.gamug.evangeliza.domain.annotations.Highlights
import io.github.gamug.evangeliza.domain.annotations.NoteDraft
import io.github.gamug.evangeliza.domain.annotations.Stamps
import io.github.gamug.evangeliza.domain.annotations.StoredBookmark
import io.github.gamug.evangeliza.domain.annotations.StoredHighlight
import io.github.gamug.evangeliza.domain.annotations.StoredNote
import io.github.gamug.evangeliza.domain.annotations.TextPoint
import io.github.gamug.evangeliza.domain.annotations.VerseRange
import io.github.gamug.evangeliza.domain.annotations.chapter
import io.github.gamug.evangeliza.domain.annotations.point
import io.github.gamug.evangeliza.domain.annotations.span
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.RecordingLogSink
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class RoomAnnotationRepositoriesTest {
    private val database = DatabaseFactory.inMemory(RuntimeEnvironment.getApplication())
    private val bookmarks = RoomBookmarkRepository(database)
    private val highlights = RoomHighlightRepository(database)
    private val notes = RoomNoteRepository(database)
    private val ref = ChapterRef(1, 1)

    @After
    fun closeDatabase() {
        database.close()
    }

    private fun range(book: Int, chapter: Int, verse: Int) =
        VerseRange(VerseId(book, chapter, verse), VerseId(book, chapter, verse))

    private fun words() = ExactWords("rvg_2004", TextPoint(1, 0), TextPoint(1, 4), "huella")

    // The words fixture names verse 1, so each row is a range of the same verse number.
    private fun highlight(noteId: Long? = null, verses: VerseRange = range(1, 1, 1), at: Long = 1) =
        StoredHighlight(
            0,
            HighlightDraft(verses, words(), HighlightColor.BLUE, noteId),
            Stamps(at, at)
        )

    private fun insert(vararg rows: StoredHighlight) = runBlocking {
        highlights.apply(HighlightChanges(emptySet(), emptyList(), rows.toList()))
    }

    private suspend fun addNote(book: Int = 1, chapter: Int = 1, verse: Int = 1) = notes.add(
        NoteDraft(
            range(book, chapter, verse),
            "Nota inventada",
            ExactWords("rvg_2004", TextPoint(verse, 0), TextPoint(verse, 4), "huella"),
            HighlightColor.YELLOW
        ),
        at = 7
    )

    private suspend fun count(table: String): Long = database.useWriterConnection { connection ->
        connection.usePrepared("SELECT COUNT(*) FROM $table") {
            it.step()
            it.getLong(0)
        }
    }

    @Test
    fun aChapterQueryReturnsOnlyThatChapter() = runBlocking {
        val places = listOf(1 to 1, 1 to 10, 11 to 1, 1 to 2)
        bookmarks.add(places.map { (book, chapter) -> VerseId(book, chapter, 1) }, at = 1)
        places.forEach { (book, chapter) ->
            insert(highlight(verses = range(book, chapter, 1)))
            addNote(book, chapter, verse = 2)
        }

        assertEquals(setOf(VerseId(1, 1, 1)), bookmarks.inChapter(ref))
        // The free highlight and the one of the note.
        val found = highlights.inChapter(ref).map { it.draft.verses }
        assertEquals(2, found.size)
        assertEquals(setOf(range(1, 1, 1), range(1, 1, 2)), found.toSet())
        assertEquals(listOf(range(1, 1, 2)), notes.inChapter(ref).map { it.verses })
    }

    @Test
    fun addingABookmarkAgainKeepsItsCreationTime() = runBlocking {
        bookmarks.add(listOf(VerseId(1, 1, 1)), at = 5)
        bookmarks.add(listOf(VerseId(1, 1, 1), VerseId(1, 1, 2)), at = 9)

        val times = database.useWriterConnection { connection ->
            connection.usePrepared("SELECT created_at FROM bookmark ORDER BY verse_id") {
                buildList { while (it.step()) add(it.getLong(0)) }
            }
        }

        assertEquals(listOf(5L, 9L), times)
    }

    @Test
    fun highlightsAreOrderedByLastChange() = runBlocking {
        insert(highlight(at = 9), highlight(at = 3))

        assertEquals(listOf(3L, 9L), highlights.inChapter(ref).map { it.stamps.updatedAt })
    }

    @Test
    fun changesDeleteThenUpdateThenInsert() = runBlocking {
        val first = addNote()
        val second = addNote(verse = 2)
        val (one, two) = highlights.inChapter(ref).sortedBy { it.draft.noteId }
        // The note link is unique, so any other order would fail.
        val changes = HighlightChanges(
            deleteIds = setOf(one.id),
            updates = listOf(two.copy(draft = two.draft.copy(noteId = first))),
            inserts = listOf(highlight(noteId = second, at = 20))
        )

        highlights.apply(changes)

        assertEquals(
            listOf(first, second),
            highlights.inChapter(ref).mapNotNull { it.draft.noteId }.sorted()
        )
    }

    @Test
    fun emptyChangesDoNothing() = runBlocking {
        highlights.apply(HighlightChanges(emptySet(), emptyList(), emptyList()))

        assertEquals(0L, count("highlight"))
    }

    @Test
    fun addingANoteCreatesExactlyOneLinkedHighlight() = runBlocking {
        val id = addNote()

        val stored = highlights.inChapter(ref).single()

        assertEquals(1L, count("note"))
        assertEquals(1L, count("highlight"))
        assertEquals(
            HighlightDraft(range(1, 1, 1), words(), HighlightColor.YELLOW, id),
            stored.draft
        )
        assertEquals(Stamps(7, 7), stored.stamps)
        assertEquals(7L, notes.inChapter(ref).single().updatedAt)
    }

    @Test
    fun deletingANoteCascadesToItsHighlightOnly() = runBlocking {
        val id = addNote()
        insert(highlight())

        assertEquals(1, database.noteDao().delete(id))

        assertEquals(listOf<Long?>(null), highlights.inChapter(ref).map { it.draft.noteId })
    }

    @Test
    fun rowsThatCannotBeReadAreSkipped() = runBlocking {
        insert(highlight(), highlight(), highlight())
        database.useWriterConnection { connection ->
            listOf(
                "UPDATE highlight SET color = 'red' WHERE id = 1",
                "UPDATE highlight SET last_verse_id = '1-1-x' WHERE id = 2",
                "INSERT INTO bookmark VALUES('1-1-x', 1)",
                "INSERT INTO note VALUES(9, '1-1-x', '1-1-x', 'Nota inventada', 1, 1)"
            ).forEach { sql -> connection.usePrepared(sql) { it.step() } }
        }

        assertEquals(listOf(3L), highlights.inChapter(ref).map { it.id })
        assertEquals(emptySet<VerseId>(), bookmarks.inChapter(ref))
        assertEquals(0, notes.inChapter(ref).size)
    }

    @Test
    fun removingANoteKeepsAFreeHighlightOnTheSameWords() = runBlocking {
        val id = addNote()
        insert(highlight())

        assertEquals(true, notes.remove(id))
        assertEquals(false, notes.remove(id))

        assertEquals(0L, count("note"))
        assertEquals(listOf<Long?>(null), highlights.inChapter(ref).map { it.draft.noteId })
    }

    @Test
    fun removingBookmarksLeavesTheOthers() = runBlocking {
        bookmarks.add(listOf(VerseId(1, 1, 1), VerseId(1, 1, 2)), at = 1)
        bookmarks.add(listOf(VerseId(1, 1, 3)), at = 2)

        bookmarks.remove(listOf(VerseId(1, 1, 2)))

        assertEquals(
            listOf(StoredBookmark(VerseId(1, 1, 3), 2), StoredBookmark(VerseId(1, 1, 1), 1)),
            bookmarks.all()
        )
    }

    @Test
    fun editChangesTheBodyAndTimeOnly() = runBlocking {
        val id = addNote()

        assertEquals(true, notes.edit(id, "Otra nota inventada", at = 9))
        assertEquals(false, notes.edit(id + 1, "Otra nota inventada", at = 9))

        assertEquals(
            StoredNote(id, range(1, 1, 1), "Otra nota inventada", Stamps(7, 9)),
            notes.note(id)
        )
        assertEquals(null, notes.note(id + 1))
        assertEquals(1L, count("highlight"))
    }

    @Test
    fun theNoteListIsNewestFirstWithShortSnippets() = runBlocking {
        val first = addNote()
        val second = addNote(verse = 2)
        notes.edit(first, "a".repeat(500), at = 20)

        val listed = notes.listed()

        assertEquals(listOf(first, second), listed.map { it.id })
        assertEquals("a".repeat(280), listed.first().snippet)
        assertEquals(20L, listed.first().updatedAt)
    }

    @Test
    fun aWholeVerseRemainderCanBeRemovedLater() = runBlocking {
        val verses = VerseRange(VerseId(1, 1, 1), VerseId(1, 1, 3))
        val whole = HighlightDraft(verses, null, HighlightColor.BLUE, null)
        insert(StoredHighlight(0, whole, Stamps(1, 1)))
        val writes = AnnotationWrites(RedactingLogger(RecordingLogSink()))
        val useCase = Highlights(highlights, FakeReadingRepository(), writes)

        useCase.remove(chapter(), listOf(span(point(2, 0), point(2, 4))))
        useCase.remove(chapter(), listOf(span(point(3, 0), point(3, 4))))

        assertEquals(
            listOf(whole.copy(verses = range(1, 1, 1))),
            highlights.inChapter(ref).map { it.draft }
        )
    }

    @Test
    fun theMarksOfAChapterCombineTheThreeKinds() = runBlocking {
        bookmarks.add(listOf(VerseId(1, 1, 2)), at = 1)
        val id = addNote(verse = 3)

        val marks = GetChapterAnnotations(bookmarks, highlights, notes)(chapter())

        assertEquals(true, marks.of(2).bookmarked)
        assertEquals(listOf(id), marks.of(3).noteIds)
        assertEquals(1, marks.of(3).highlights.size)
    }
}
