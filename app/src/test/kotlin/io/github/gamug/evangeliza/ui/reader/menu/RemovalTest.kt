package io.github.gamug.evangeliza.ui.reader.menu

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.annotations.HighlightColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RemovalTest {
    private val chapter = markChapter()

    @Test
    fun bodyNamesTheColorOnlyWhenUniform() {
        val spans = listOf(markSpan())
        val uniform = Removal.Highlight(chapter, spans, HighlightColor.GREEN, "Libro inventado 2:1")
        val mixed = Removal.Highlight(chapter, spans, null, "Libro inventado 2:1")

        assertEquals(RemovalText.HIGHLIGHT_COLOR, uniform.text)
        assertEquals(RemovalText.HIGHLIGHT, mixed.text)
    }

    @Test
    fun eachRemovalWritesItsOwnRemoval() {
        val id = VerseId(1, 2, 1)

        val bookmark = Removal.Bookmark(listOf(id), "ref")
        val highlight = Removal.Highlight(chapter, listOf(markSpan()), null, "ref")
        val note = Removal.Note(4, "ref")

        assertEquals(MarkWrite.RemoveBookmarks(listOf(id)), bookmark.write)
        assertEquals(MarkWrite.RemoveHighlight(chapter, listOf(markSpan())), highlight.write)
        assertEquals(MarkWrite.RemoveNote(4), note.write)
        assertTrue(note.fromEditor)
        assertFalse(bookmark.fromEditor || highlight.fromEditor)
        assertEquals(RemovalText.BOOKMARK, bookmark.text)
        assertEquals(RemovalText.NOTE, note.text)
    }
}
