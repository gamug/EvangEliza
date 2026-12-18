package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.domain.reading.ChapterRef

/** Domain layer: stored notes. Failures are thrown as `DomainException`. */
interface NoteRepository {
    suspend fun inChapter(ref: ChapterRef): List<NoteHeader>

    /** Stores the note and its highlight together, or neither; returns the new note id. */
    suspend fun add(draft: NoteDraft, at: Long): Long
}
