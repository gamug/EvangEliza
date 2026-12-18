package io.github.gamug.evangeliza.domain.annotations

/** Domain layer: a note without its body, so that loading a chapter stays light. */
data class NoteHeader(val id: Long, val verses: VerseRange, val updatedAt: Long)
