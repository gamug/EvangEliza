package io.github.gamug.evangeliza.domain.annotations

/** Domain layer: one row of the list of bookmarks and notes; [noteId] is null for a bookmark. */
data class AnnotationEntry(
    val verses: VerseRange,
    val bookmarked: Boolean,
    val noteId: Long?,
    val snippet: Snippet,
    val changedAt: Long
)
