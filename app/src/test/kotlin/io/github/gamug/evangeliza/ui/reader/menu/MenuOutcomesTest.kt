package io.github.gamug.evangeliza.ui.reader.menu

import androidx.compose.material3.SnackbarDuration
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.annotations.HighlightColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MenuOutcomesTest {
    private val menu = VerseMenuState()
    private val chapter = markChapter()
    private val id = VerseId(1, 2, 1)
    private val editor =
        NoteEditorTarget(chapter, "Libro inventado 2:1", "Texto", markSpan(), null, "")

    private fun saved(write: MarkWrite) = WriteOutcome(write, saved = true)

    @Test
    fun savedBookmarkClosesAndSaysSaved() {
        menu.tapVerse(1)

        val one = menu.onOutcome(saved(MarkWrite.AddBookmarks(listOf(id))))
        menu.tapVerse(1)
        val many = menu.onOutcome(saved(MarkWrite.AddBookmarks(listOf(id, VerseId(1, 2, 2)))))

        assertEquals(Notice.SAVED_ONE, one)
        assertEquals(Notice.SAVED_MANY, many)
        assertFalse(menu.isOpen)
    }

    @Test
    fun savedHighlightClosesWithoutNotice() {
        menu.tapVerse(1)

        val write = MarkWrite.ApplyHighlight(chapter, listOf(markSpan()), HighlightColor.YELLOW)
        val notice = menu.onOutcome(saved(write))

        assertEquals(Notice.NONE, notice)
        assertFalse(menu.isOpen)
    }

    @Test
    fun savedRemovalClosesDialogAndMenu() {
        menu.tapVerse(1)
        menu.removal = Removal.Bookmark(listOf(id), "Libro inventado 2:1")
        menu.editor = editor

        val notice = menu.onOutcome(saved(MarkWrite.RemoveBookmarks(listOf(id))))

        assertEquals(Notice.NONE, notice)
        assertNull(menu.removal)
        assertNull(menu.editor)
        assertFalse(menu.isOpen)
    }

    @Test
    fun failureClosesTheDialogAndKeepsTheOrigin() {
        menu.tapVerse(1)
        menu.stripOpen = true
        menu.removal = Removal.Bookmark(listOf(id), "Libro inventado 2:1")

        val notice = menu.onOutcome(
            WriteOutcome(MarkWrite.RemoveBookmarks(listOf(id)), saved = false)
        )

        assertEquals(Notice.FAILED, notice)
        assertNull(menu.removal)
        assertTrue(menu.isOpen)
        assertTrue(menu.stripOpen)
    }

    @Test
    fun savedNoteClosesTheEditor() {
        menu.editor = editor

        val notice = menu.onOutcome(saved(MarkWrite.AddNote(chapter, markSpan(), "Nota")))
        menu.editor = editor
        val edited = menu.onOutcome(saved(MarkWrite.EditNote(3, "Otra")))

        assertEquals(Notice.NOTE_SAVED, notice)
        assertEquals(Notice.NOTE_SAVED, edited)
        assertNull(menu.editor)
    }

    @Test
    fun failureLastsUntilDismissedWithTalkBack() {
        assertEquals(SnackbarDuration.Indefinite, failureDuration(talkBackOn = true))
        assertEquals(SnackbarDuration.Long, failureDuration(talkBackOn = false))
    }
}
