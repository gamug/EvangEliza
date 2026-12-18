package io.github.gamug.evangeliza.domain.annotations

/**
 * Domain layer: the marks of one verse. [highlights] is in paint order; [noteIds] holds every note
 * whose range contains the verse.
 */
data class VerseAnnotations(
    val bookmarked: Boolean,
    val highlights: List<HighlightPiece>,
    val noteIds: List<Long>
) {
    companion object {
        val NONE = VerseAnnotations(false, emptyList(), emptyList())
    }
}
