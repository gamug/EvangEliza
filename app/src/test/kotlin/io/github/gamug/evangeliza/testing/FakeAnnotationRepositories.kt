package io.github.gamug.evangeliza.testing

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.annotations.BookmarkRepository
import io.github.gamug.evangeliza.domain.annotations.HighlightChanges
import io.github.gamug.evangeliza.domain.annotations.HighlightRepository
import io.github.gamug.evangeliza.domain.annotations.NoteDraft
import io.github.gamug.evangeliza.domain.annotations.NoteHeader
import io.github.gamug.evangeliza.domain.annotations.NoteListing
import io.github.gamug.evangeliza.domain.annotations.NoteRepository
import io.github.gamug.evangeliza.domain.annotations.StoredBookmark
import io.github.gamug.evangeliza.domain.annotations.StoredHighlight
import io.github.gamug.evangeliza.domain.annotations.StoredNote
import io.github.gamug.evangeliza.domain.reading.ChapterRef

/**
 * Test helper: the three annotation repositories in memory. They record what they are asked to
 * write; set [failWith] to make every call fail.
 */
class FakeAnnotationRepositories {
    var failWith: DomainException? = null

    /** The number of calls made, failed ones included. */
    var calls = 0
        private set

    var storedHighlights = emptyList<StoredHighlight>()
    val addedBookmarks = mutableListOf<Pair<List<VerseId>, Long>>()
    val appliedChanges = mutableListOf<HighlightChanges>()
    val addedNotes = mutableListOf<Pair<NoteDraft, Long>>()
    val removedBookmarks = mutableListOf<List<VerseId>>()
    val editedNotes = mutableListOf<Triple<Long, String, Long>>()
    val removedNotes = mutableListOf<Long>()
    var storedBookmarks = emptyList<StoredBookmark>()
    var listedNotes = emptyList<NoteListing>()
    var storedNote: StoredNote? = null

    /** The bookmarks and the note headers that a read of a chapter answers. */
    var chapterBookmarks = emptySet<VerseId>()
    var chapterNotes = emptyList<NoteHeader>()

    /** What an edit of a note answers: whether the note exists. */
    var noteExists = true

    val bookmarks: BookmarkRepository = object : BookmarkRepository {
        override suspend fun inChapter(ref: ChapterRef): Set<VerseId> = answer { chapterBookmarks }

        override suspend fun add(ids: Collection<VerseId>, at: Long) {
            answer { addedBookmarks.add(ids.toList() to at) }
        }

        override suspend fun remove(ids: Collection<VerseId>) {
            answer { removedBookmarks.add(ids.toList()) }
        }

        override suspend fun all(): List<StoredBookmark> = answer { storedBookmarks }
    }

    val highlights: HighlightRepository = object : HighlightRepository {
        override suspend fun inChapter(ref: ChapterRef): List<StoredHighlight> =
            answer { storedHighlights }

        override suspend fun apply(changes: HighlightChanges) {
            answer { appliedChanges.add(changes) }
        }
    }

    val notes: NoteRepository = object : NoteRepository {
        override suspend fun inChapter(ref: ChapterRef): List<NoteHeader> = answer { chapterNotes }

        override suspend fun add(draft: NoteDraft, at: Long): Long = answer {
            addedNotes.add(draft to at)
            addedNotes.size.toLong()
        }

        override suspend fun edit(id: Long, body: String, at: Long): Boolean = answer {
            editedNotes.add(Triple(id, body, at))
            noteExists
        }

        override suspend fun remove(id: Long): Boolean = answer {
            removedNotes.add(id)
            noteExists
        }

        override suspend fun note(id: Long): StoredNote? = answer { storedNote }

        override suspend fun listed(): List<NoteListing> = answer { listedNotes }
    }

    private fun <T> answer(block: () -> T): T {
        calls++
        failWith?.let { throw it }
        return block()
    }
}
