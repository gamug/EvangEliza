package io.github.gamug.evangeliza.domain.annotations

/** Domain layer: a stored highlight. */
data class StoredHighlight(val id: Long, val draft: HighlightDraft, val stamps: Stamps)
