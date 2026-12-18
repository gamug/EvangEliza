package io.github.gamug.evangeliza.ui.reader.menu

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.annotations.HighlightColor
import io.github.gamug.evangeliza.domain.annotations.TextSpan
import io.github.gamug.evangeliza.domain.reading.Chapter

/** Which words the dialog of a removal says. */
internal enum class RemovalText { BOOKMARK, HIGHLIGHT_COLOR, HIGHLIGHT, NOTE }

/** A removal that the reader has to confirm (S-10). */
internal sealed interface Removal {
    /** What a confirmed removal writes. */
    val write: MarkWrite

    /** True when the removal was asked from the note editor, which closes with it. */
    val fromEditor: Boolean
    val reference: String
    val text: RemovalText

    data class Bookmark(val ids: List<VerseId>, override val reference: String) : Removal {
        override val write: MarkWrite get() = MarkWrite.RemoveBookmarks(ids)
        override val fromEditor: Boolean get() = false
        override val text: RemovalText get() = RemovalText.BOOKMARK
    }

    /** [color] is set only when every verse shares one, and then the dialog names it. */
    data class Highlight(
        val chapter: Chapter,
        val spans: List<TextSpan>,
        val color: HighlightColor?,
        override val reference: String
    ) : Removal {
        override val write: MarkWrite get() = MarkWrite.RemoveHighlight(chapter, spans)
        override val fromEditor: Boolean get() = false
        override val text: RemovalText
            get() = if (color != null) RemovalText.HIGHLIGHT_COLOR else RemovalText.HIGHLIGHT
    }

    data class Note(val noteId: Long, override val reference: String) : Removal {
        override val write: MarkWrite get() = MarkWrite.RemoveNote(noteId)
        override val fromEditor: Boolean get() = true
        override val text: RemovalText get() = RemovalText.NOTE
    }
}

/**
 * What the note editor (S-09) shows. [span] is the words of a new note and [noteId] the note being
 * edited, whose [body] is its text; [versesText] is the verse text to quote above the field.
 */
internal data class NoteEditorTarget(
    val chapter: Chapter,
    val reference: String,
    val versesText: String,
    val span: TextSpan?,
    val noteId: Long?,
    val body: String
)
