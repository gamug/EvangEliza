package io.github.gamug.evangeliza.domain.annotations

/** Domain layer: a note as the list of bookmarks and notes shows it. */
data class NoteListing(
    val id: Long,
    val verses: VerseRange,
    val snippet: String,
    val updatedAt: Long
)
