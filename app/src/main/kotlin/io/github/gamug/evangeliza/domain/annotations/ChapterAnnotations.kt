package io.github.gamug.evangeliza.domain.annotations

/** Domain layer: the marks of one chapter as one version shows them, by verse number. */
data class ChapterAnnotations(
    val versionCode: String,
    val verses: Map<Int, VerseAnnotations>,
    val notes: List<NoteHeader>,
    val highlights: List<StoredHighlight>
) {
    fun of(verse: Int): VerseAnnotations = verses[verse] ?: VerseAnnotations.NONE
}
