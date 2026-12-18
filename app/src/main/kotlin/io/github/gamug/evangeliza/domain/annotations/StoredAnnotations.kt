package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.core.bible.VerseId

/** Domain layer: what is stored for one chapter. */
data class StoredAnnotations(
    val bookmarks: Set<VerseId>,
    val highlights: List<StoredHighlight>,
    val notes: List<NoteHeader>
)
