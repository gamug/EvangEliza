package io.github.gamug.evangeliza.domain.annotations

/** Domain layer: a stored note. */
data class StoredNote(val id: Long, val verses: VerseRange, val body: String, val stamps: Stamps)
