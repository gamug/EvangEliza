package io.github.gamug.evangeliza.domain.annotations

/** Domain layer: a note to add, with the highlight of its words. */
data class NoteDraft(
    val verses: VerseRange,
    val body: String,
    val highlight: ExactWords,
    val color: HighlightColor
)
