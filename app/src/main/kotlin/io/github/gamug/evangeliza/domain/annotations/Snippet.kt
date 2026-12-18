package io.github.gamug.evangeliza.domain.annotations

/** Domain layer: the text that stands for an entry of the list of bookmarks and notes. */
sealed interface Snippet {
    /** The start of a note. */
    data class NoteText(val body: String) : Snippet

    /** The bookmarked verse in the active version. */
    data class VerseText(val text: String) : Snippet

    data object NotInVersion : Snippet
}
