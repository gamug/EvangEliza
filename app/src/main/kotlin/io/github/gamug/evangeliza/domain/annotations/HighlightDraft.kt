package io.github.gamug.evangeliza.domain.annotations

/**
 * Domain layer: what a highlight holds. A null [exact] means whole verses in every version;
 * [noteId] is set only on the highlight that a note created.
 */
data class HighlightDraft(
    val verses: VerseRange,
    val exact: ExactWords?,
    val color: HighlightColor,
    val noteId: Long?
) {
    init {
        require(
            exact == null ||
                (exact.start.verse == verses.first.verse && exact.end.verse == verses.last.verse)
        ) { "the exact words do not match the verses" }
    }
}
