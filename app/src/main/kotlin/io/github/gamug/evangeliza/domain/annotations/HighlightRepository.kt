package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.domain.reading.ChapterRef

/** Domain layer: stored highlights. Failures are thrown as `DomainException`. */
interface HighlightRepository {
    /** Ordered by last change, then id. */
    suspend fun inChapter(ref: ChapterRef): List<StoredHighlight>

    /** All of [changes] or none. */
    suspend fun apply(changes: HighlightChanges)
}
