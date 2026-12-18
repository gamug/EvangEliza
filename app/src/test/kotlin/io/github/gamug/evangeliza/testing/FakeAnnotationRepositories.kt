package io.github.gamug.evangeliza.testing

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.annotations.BookmarkRepository
import io.github.gamug.evangeliza.domain.annotations.HighlightChanges
import io.github.gamug.evangeliza.domain.annotations.HighlightRepository
import io.github.gamug.evangeliza.domain.annotations.NoteDraft
import io.github.gamug.evangeliza.domain.annotations.NoteHeader
import io.github.gamug.evangeliza.domain.annotations.NoteRepository
import io.github.gamug.evangeliza.domain.annotations.StoredHighlight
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

    val bookmarks: BookmarkRepository = object : BookmarkRepository {
        override suspend fun inChapter(ref: ChapterRef): Set<VerseId> = answer { emptySet() }

        override suspend fun add(ids: Collection<VerseId>, at: Long) {
            answer { addedBookmarks.add(ids.toList() to at) }
        }
    }

    val highlights: HighlightRepository = object : HighlightRepository {
        override suspend fun inChapter(ref: ChapterRef): List<StoredHighlight> =
            answer { storedHighlights }

        override suspend fun apply(changes: HighlightChanges) {
            answer { appliedChanges.add(changes) }
        }
    }

    val notes: NoteRepository = object : NoteRepository {
        override suspend fun inChapter(ref: ChapterRef): List<NoteHeader> = answer { emptyList() }

        override suspend fun add(draft: NoteDraft, at: Long): Long = answer {
            addedNotes.add(draft to at)
            addedNotes.size.toLong()
        }
    }

    private fun <T> answer(block: () -> T): T {
        calls++
        failWith?.let { throw it }
        return block()
    }
}
