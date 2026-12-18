package io.github.gamug.evangeliza.ui.reader

import io.github.gamug.evangeliza.core.bible.VerseId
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
import io.github.gamug.evangeliza.domain.annotations.NoteHeader
import io.github.gamug.evangeliza.domain.annotations.NoteListing
import io.github.gamug.evangeliza.domain.annotations.NoteRepository
import io.github.gamug.evangeliza.domain.annotations.Notes
import io.github.gamug.evangeliza.domain.annotations.StoredBookmark
import io.github.gamug.evangeliza.domain.annotations.StoredHighlight
import io.github.gamug.evangeliza.domain.annotations.StoredNote
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.ReadingRepository

/** Test helper: annotations that hold nothing, store nothing and log nothing. */
fun quietAnnotations(reading: ReadingRepository): Annotations {
    val writes = AnnotationWrites(quietLogger())
    return Annotations(
        chapter = GetChapterAnnotations(NoBookmarks, NoHighlights, NoNotes),
        bookmarks = Bookmarks(NoBookmarks, writes),
        highlights = Highlights(NoHighlights, reading, writes),
        notes = Notes(NoNotes, writes),
        list = ListAnnotations(NoBookmarks, NoNotes, reading)
    )
}

private object NoBookmarks : BookmarkRepository {
    override suspend fun inChapter(ref: ChapterRef): Set<VerseId> = emptySet()

    override suspend fun add(ids: Collection<VerseId>, at: Long) = Unit

    override suspend fun remove(ids: Collection<VerseId>) = Unit

    override suspend fun all(): List<StoredBookmark> = emptyList()
}

private object NoHighlights : HighlightRepository {
    override suspend fun inChapter(ref: ChapterRef): List<StoredHighlight> = emptyList()

    override suspend fun apply(changes: HighlightChanges) = Unit
}

private object NoNotes : NoteRepository {
    override suspend fun inChapter(ref: ChapterRef): List<NoteHeader> = emptyList()

    override suspend fun add(draft: NoteDraft, at: Long): Long = 1

    override suspend fun edit(id: Long, body: String, at: Long): Boolean = false

    override suspend fun remove(id: Long): Boolean = false

    override suspend fun note(id: Long): StoredNote? = null

    override suspend fun listed(): List<NoteListing> = emptyList()
}
