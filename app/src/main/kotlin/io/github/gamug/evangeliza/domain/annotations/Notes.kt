package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.domain.reading.Chapter

private const val ADD = "add_note"

/** The longest note body: a much longer row could be stored and then never read back. */
const val MAX_NOTE_LENGTH = 200_000

/** The color of the highlight that a note creates. */
val NOTE_HIGHLIGHT_COLOR = HighlightColor.YELLOW

/** Domain layer: the note actions (FR-011). */
class Notes(private val repository: NoteRepository, private val writes: AnnotationWrites) {
    /**
     * Adds a note with the verbatim [body] on the verses of [span], selected in [chapter], and
     * highlights its words; both are stored, or neither. Returns the new note id.
     */
    suspend fun add(chapter: Chapter, span: TextSpan, body: String): SaveResult<Long> {
        val hash = chapter.fingerprintOf(span)
        if (hash == null || body.isBlank() || body.length > MAX_NOTE_LENGTH) {
            return writes.rejected(ADD)
        }
        val words = ExactWords(span.versionCode, span.start, span.end, hash)
        val draft = NoteDraft(span.verses, body, words, NOTE_HIGHLIGHT_COLOR)
        val fields = mapOf(
            "spans" to 1,
            "verses" to span.verseCount,
            "version" to chapter.version.code
        )
        return writes.save(ADD, fields) { at -> repository.add(draft, at) }
    }
}
