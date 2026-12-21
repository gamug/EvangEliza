package io.github.gamug.evangeliza.ui.reader.menu

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.annotations.HighlightColor
import io.github.gamug.evangeliza.domain.annotations.TextSpan
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.ChapterRef

/** A change of bookmarks, highlights or notes that the verse menu asks for. */
sealed interface MarkWrite {
    data class AddBookmarks(val ids: List<VerseId>) : MarkWrite

    data class RemoveBookmarks(val ids: List<VerseId>) : MarkWrite

    data class ApplyHighlight(
        val chapter: Chapter,
        val spans: List<TextSpan>,
        val color: HighlightColor
    ) : MarkWrite

    data class RemoveHighlight(val chapter: Chapter, val spans: List<TextSpan>) : MarkWrite

    data class AddNote(val chapter: Chapter, val span: TextSpan, val body: String) : MarkWrite

    data class EditNote(val id: Long, val body: String) : MarkWrite

    data class RemoveNote(val id: Long) : MarkWrite
}

/** How a write ended: [saved] is false when it could not be stored. */
data class WriteOutcome(val write: MarkWrite, val saved: Boolean)

/** What a tap in the list of bookmarks and notes asks of the reader once its chapter is shown. */
sealed interface ListRequest {
    val ref: ChapterRef

    /** Opens the note [noteId] in the editor. */
    data class OpenNote(val noteId: Long, override val ref: ChapterRef) : ListRequest

    /** Flashes [verse], a bookmarked verse. */
    data class Flash(override val ref: ChapterRef, val verse: Int) : ListRequest
}
