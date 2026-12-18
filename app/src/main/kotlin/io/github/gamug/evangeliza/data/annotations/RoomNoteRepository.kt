package io.github.gamug.evangeliza.data.annotations

import io.github.gamug.evangeliza.data.db.EvangelizaDatabase
import io.github.gamug.evangeliza.data.db.entities.NoteEntity
import io.github.gamug.evangeliza.data.db.entities.StampColumns
import io.github.gamug.evangeliza.data.db.limitedQuery
import io.github.gamug.evangeliza.domain.annotations.HighlightDraft
import io.github.gamug.evangeliza.domain.annotations.NoteDraft
import io.github.gamug.evangeliza.domain.annotations.NoteHeader
import io.github.gamug.evangeliza.domain.annotations.NoteListing
import io.github.gamug.evangeliza.domain.annotations.NoteRepository
import io.github.gamug.evangeliza.domain.annotations.Stamps
import io.github.gamug.evangeliza.domain.annotations.StoredHighlight
import io.github.gamug.evangeliza.domain.annotations.StoredNote
import io.github.gamug.evangeliza.domain.reading.ChapterRef

/** Data layer: [NoteRepository] over Room. */
class RoomNoteRepository(private val database: EvangelizaDatabase) : NoteRepository {
    private val notes = database.noteDao()
    private val highlights = database.highlightDao()

    override suspend fun inChapter(ref: ChapterRef): List<NoteHeader> = limitedQuery {
        val (from, until) = chapterBounds(ref)
        notes.inChapter(from, until).mapNotNull(::toHeader)
    }

    override suspend fun add(draft: NoteDraft, at: Long): Long = database.writeAtomically {
        val id = notes.insert(
            NoteEntity(
                id = 0,
                firstVerseId = draft.verses.first.toString(),
                lastVerseId = draft.verses.last.toString(),
                body = draft.body,
                stamps = StampColumns(at, at)
            )
        )
        val highlight = HighlightDraft(draft.verses, draft.highlight, draft.color, noteId = id)
        highlights.insert(listOf(toEntity(StoredHighlight(0, highlight, Stamps(at, at)))))
        id
    }

    override suspend fun edit(id: Long, body: String, at: Long): Boolean =
        database.writeAtomically { notes.updateBody(id, body, at) > 0 }

    override suspend fun remove(id: Long): Boolean = database.writeAtomically {
        highlights.deleteForNote(id)
        notes.delete(id) > 0
    }

    override suspend fun note(id: Long): StoredNote? = limitedQuery {
        notes.byId(id)?.let(::toStoredNote)
    }

    override suspend fun listed(): List<NoteListing> = limitedQuery {
        notes.listed().mapNotNull(::toListing)
    }
}
