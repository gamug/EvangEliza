package io.github.gamug.evangeliza.ui.reader.menu

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.MutableState
import io.github.gamug.evangeliza.domain.annotations.HighlightColor
import io.github.gamug.evangeliza.domain.annotations.StoredNote
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.passageReference
import io.github.gamug.evangeliza.ui.reader.ChapterTextState
import io.github.gamug.evangeliza.ui.reader.MarkActions
import io.github.gamug.evangeliza.ui.reader.ReaderUiState

/** The two places where the menu says something: over its sheet, and inside the note editor. */
internal class NoticeHosts(val menu: SnackbarHostState, val editor: SnackbarHostState)

/**
 * What the rows of the verse menu do over the chapter of [loaded]. A write goes to [marks] and
 * the next one waits until its outcome is back, which [writing] tells. Without [marks] the rows
 * of the marks do nothing.
 */
internal class MenuContext(
    private val loaded: ReaderUiState.Loaded,
    val menu: VerseMenuState,
    private val textState: ChapterTextState,
    private val marks: MarkActions?,
    val writing: MutableState<Boolean>,
    val hosts: NoticeHosts
) {
    private val chapter: Chapter get() = loaded.chapter

    /** Closes the menu; a free selection that the menu acted on is cleared with it. */
    fun dismiss() {
        if (menu.target is MenuTarget.Words) textState.selection = null
        menu.close()
    }

    fun send(write: MarkWrite) {
        val actions = marks ?: return
        if (writing.value) return
        writing.value = true
        actions.onWrite(write)
    }

    /** Guardar: stores the missing bookmarks, or asks to remove them when all are there. */
    fun bookmark(applied: AppliedMarks) {
        val target = menu.target ?: return
        if (marks == null) return
        val ids = target.verseIds(chapter)
        if (applied.bookmarked) {
            menu.removal = Removal.Bookmark(ids, target.reference(chapter))
        } else {
            send(
                MarkWrite.AddBookmarks(
                    ids.filter {
                        loaded.marks?.of(it.verse)?.bookmarked != true
                    }
                )
            )
        }
    }

    /** A tap on a color of the strip, or on Quitar when [color] is null. */
    fun highlight(color: HighlightColor?, applied: AppliedMarks) {
        val target = menu.target ?: return
        val spans = target.spans(chapter)
        if (marks == null || spans.isEmpty()) return
        if (color == null || color == applied.color) {
            menu.removal =
                Removal.Highlight(chapter, spans, applied.color, target.reference(chapter))
        } else {
            send(MarkWrite.ApplyHighlight(chapter, spans, color))
        }
    }

    /**
     * Añadir nota opens the editor on the target; with a note over exactly these verses it opens
     * that note. False when that note cannot be read, and then nothing opens.
     */
    suspend fun note(applied: AppliedMarks): Boolean {
        val target = menu.target
        val actions = marks
        if (target == null || actions == null) return true
        val header = applied.note
        val editor = if (header == null) {
            newNote(chapter, target)
        } else {
            actions.loadNote(header.id)?.let { editorOf(chapter, it) }
        }
        if (editor != null) {
            if (target is MenuTarget.Words) textState.selection = null
            menu.startEditor(editor)
        }
        return editor != null || header == null
    }

    fun saveNote(editor: NoteEditorTarget, body: String) {
        val id = editor.noteId
        val span = editor.span
        when {
            id != null -> send(MarkWrite.EditNote(id, body))
            span != null -> send(MarkWrite.AddNote(editor.chapter, span, body))
        }
    }

    /** Takes the outcome of a write into the menu; says what to show. */
    fun onOutcome(outcome: WriteOutcome): Notice {
        writing.value = false
        val wasWords = menu.target is MenuTarget.Words
        val notice = menu.onOutcome(outcome)
        if (wasWords && !menu.isOpen) textState.selection = null
        return notice
    }

    /** The editor says things itself while it is open. */
    fun noticeHost(): SnackbarHostState = if (menu.editor != null) hosts.editor else hosts.menu

    fun confirmRemoval() {
        menu.removal?.let { send(it.write) }
    }
}

// The editor of a new note over the words of [target]; null when they are not one run.
private fun newNote(chapter: Chapter, target: MenuTarget): NoteEditorTarget? {
    val span = target.noteSpan(chapter) ?: return null
    val quote = when (target) {
        is MenuTarget.Words -> target.picked.text
        is MenuTarget.Verses -> textOf(chapter, target.verses)
    }
    return NoteEditorTarget(chapter, target.reference(chapter), quote, span, null, "")
}

internal fun editorOf(chapter: Chapter, note: StoredNote): NoteEditorTarget {
    val numbers = note.verses.numbers
    val reference = passageReference(chapter.book.name, chapter.number, listOf(numbers))
    return NoteEditorTarget(
        chapter,
        reference,
        textOf(chapter, numbers.toList()),
        null,
        note.id,
        note.body
    )
}

private fun textOf(chapter: Chapter, numbers: List<Int>): String =
    chapter.verses.filter { it.id.verse in numbers }.joinToString(" ") { it.text }
