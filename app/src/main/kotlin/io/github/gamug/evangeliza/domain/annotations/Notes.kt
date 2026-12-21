package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.reading.Chapter

private const val ADD = "add_note"
private const val EDIT = "edit_note"
private const val REMOVE = "remove_note"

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
        val words = chapter.trimmed(span)
        val hash = words?.let { chapter.fingerprintOf(it) }
        if (words == null || hash == null || !isStorable(body)) {
            return writes.rejected(ADD)
        }
        val exact = ExactWords(words.versionCode, words.start, words.end, hash)
        val draft = NoteDraft(words.verses, body, exact, NOTE_HIGHLIGHT_COLOR)
        val fields = mapOf(
            "spans" to 1,
            "verses" to words.verseCount,
            "version" to chapter.version.code
        )
        return writes.save(ADD, fields) { at -> repository.add(draft, at) }
    }

    /** Changes the text of a note; its verses and highlight stay. */
    suspend fun edit(id: Long, body: String): SaveResult<Unit> = if (!isStorable(body)) {
        writes.rejected(EDIT)
    } else {
        writes.save(EDIT, mapOf("ids" to 1)) { at ->
            if (!repository.edit(id, body, at)) {
                throw DomainException(ErrorCode.DATA_DAMAGED, "note not found")
            }
        }
    }

    /** Removes a note and its highlight; a note that is already gone counts as removed. */
    suspend fun remove(id: Long): SaveResult<Unit> = writes.save(REMOVE, mapOf("ids" to 1)) {
        repository.remove(id)
    }

    /** The whole note, or null; a failed read is thrown as `DomainException`. */
    suspend fun get(id: Long): StoredNote? = repository.note(id)

    private fun isStorable(body: String) = body.isNotBlank() && body.length <= MAX_NOTE_LENGTH
}
