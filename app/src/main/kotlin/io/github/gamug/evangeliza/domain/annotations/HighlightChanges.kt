package io.github.gamug.evangeliza.domain.annotations

/**
 * Domain layer: the writes one highlight action needs, applied as delete, update, then insert.
 * Inserts have id 0; all times are written exactly as given.
 */
data class HighlightChanges(
    val deleteIds: Set<Long>,
    val updates: List<StoredHighlight>,
    val inserts: List<StoredHighlight>
) {
    val isEmpty: Boolean
        get() = deleteIds.isEmpty() && updates.isEmpty() && inserts.isEmpty()
}
