package io.github.gamug.evangeliza.ui.reader

import android.content.Context
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.data.annotations.RoomBookmarkRepository
import io.github.gamug.evangeliza.data.annotations.RoomHighlightRepository
import io.github.gamug.evangeliza.data.annotations.RoomNoteRepository
import io.github.gamug.evangeliza.data.db.DatabaseFactory
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.annotations.AnnotationWrites
import io.github.gamug.evangeliza.domain.annotations.Annotations
import io.github.gamug.evangeliza.domain.annotations.BookmarkRepository
import io.github.gamug.evangeliza.domain.annotations.Bookmarks
import io.github.gamug.evangeliza.domain.annotations.GetChapterAnnotations
import io.github.gamug.evangeliza.domain.annotations.HighlightChanges
import io.github.gamug.evangeliza.domain.annotations.HighlightRepository
import io.github.gamug.evangeliza.domain.annotations.Highlights
import io.github.gamug.evangeliza.domain.annotations.ListAnnotations
import io.github.gamug.evangeliza.domain.annotations.NoteDraft
import io.github.gamug.evangeliza.domain.annotations.NoteRepository
import io.github.gamug.evangeliza.domain.annotations.Notes
import io.github.gamug.evangeliza.domain.reading.ReadingRepository

/**
 * Test helper: the real annotation use cases over an in-memory database, whose writes fail with
 * a storage error while [failing] is true. Reads always pass.
 */
class SwitchableAnnotations(context: Context, reading: ReadingRepository) {
    @Volatile
    var failing = false

    private val database = DatabaseFactory.inMemory(context)

    val annotations: Annotations

    init {
        val writes = AnnotationWrites(quietLogger())
        val bookmarks = SwitchBookmarks(RoomBookmarkRepository(database)) { failing }
        val highlights = SwitchHighlights(RoomHighlightRepository(database)) { failing }
        val notes = SwitchNotes(RoomNoteRepository(database)) { failing }
        annotations = Annotations(
            chapter = GetChapterAnnotations(bookmarks, highlights, notes),
            bookmarks = Bookmarks(bookmarks, writes),
            highlights = Highlights(highlights, reading, writes),
            notes = Notes(notes, writes),
            list = ListAnnotations(bookmarks, notes, reading)
        )
    }

    fun close() = database.close()
}

private fun fail(): Nothing = throw DomainException(ErrorCode.STORAGE_FULL, "test")

private class SwitchBookmarks(
    private val real: BookmarkRepository,
    private val failing: () -> Boolean
) : BookmarkRepository by real {
    override suspend fun add(ids: Collection<VerseId>, at: Long) {
        if (failing()) fail()
        real.add(ids, at)
    }

    override suspend fun remove(ids: Collection<VerseId>) {
        if (failing()) fail()
        real.remove(ids)
    }
}

private class SwitchHighlights(
    private val real: HighlightRepository,
    private val failing: () -> Boolean
) : HighlightRepository by real {
    override suspend fun apply(changes: HighlightChanges) {
        if (failing()) fail()
        real.apply(changes)
    }
}

private class SwitchNotes(private val real: NoteRepository, private val failing: () -> Boolean) :
    NoteRepository by real {
    override suspend fun add(draft: NoteDraft, at: Long): Long {
        if (failing()) fail()
        return real.add(draft, at)
    }

    override suspend fun edit(id: Long, body: String, at: Long): Boolean {
        if (failing()) fail()
        return real.edit(id, body, at)
    }

    override suspend fun remove(id: Long): Boolean {
        if (failing()) fail()
        return real.remove(id)
    }
}
