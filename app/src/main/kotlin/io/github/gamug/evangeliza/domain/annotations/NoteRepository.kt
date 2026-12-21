package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.domain.reading.ChapterRef

/** Domain layer: stored notes. Failures are thrown as `DomainException`. */
interface NoteRepository {
    suspend fun inChapter(ref: ChapterRef): List<NoteHeader>

    /** Stores the note and its highlight together, or neither; returns the new note id. */
    suspend fun add(draft: NoteDraft, at: Long): Long

    /** Changes the body only; false when there is no such note. */
    suspend fun edit(id: Long, body: String, at: Long): Boolean

    /** Removes the note and its highlight together; false when there is no such note. */
    suspend fun remove(id: Long): Boolean

    suspend fun note(id: Long): StoredNote?

    /** Every note, newest first. */
    suspend fun listed(): List<NoteListing>
}
