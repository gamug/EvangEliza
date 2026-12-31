package io.github.gamug.evangeliza.ui.reader.menu

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.annotations.TextPoint
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.versionInfo
import io.github.gamug.evangeliza.ui.reader.SelectedText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MenuTargetTest {
    private val chapter = Chapter(
        version = versionInfo("rvg_2004"),
        book = bookInfo(1, chapterCount = 2, name = "Libro inventado"),
        number = 2,
        verses = (1..5).map { Verse(VerseId(1, 2, it), "Frase inventada $it.") }
    )

    @Test
    fun runsGroupContiguousVerses() {
        assertEquals(listOf(1..3, 5..5), runsOf(listOf(5, 3, 1, 2)))
        assertEquals(listOf(2..2), runsOf(setOf(2)))
    }

    @Test
    fun spansAreOnePerRunWithWholeVerseOffsets() {
        val spans = MenuTarget.Verses(setOf(1, 2, 5)).spans(chapter)

        assertEquals(2, spans.size)
        assertEquals(TextPoint(1, 0), spans[0].start)
        assertEquals(TextPoint(2, "Frase inventada 2.".length), spans[0].end)
        assertEquals(TextPoint(5, 0), spans[1].start)
        assertEquals(TextPoint(5, "Frase inventada 5.".length), spans[1].end)
    }

    @Test
    fun noteSpanIsNullForNonContiguous() {
        assertNull(MenuTarget.Verses(setOf(1, 3)).noteSpan(chapter))
        assertEquals(
            TextPoint(3, 0),
            MenuTarget.Verses(setOf(3, 4)).noteSpan(chapter)?.start
        )
    }

    @Test
    fun referenceUsesCommaBetweenRuns() {
        assertEquals(
            "Libro inventado 2:1-2, 4",
            MenuTarget.Verses(setOf(4, 1, 2)).reference(chapter)
        )
        val words = MenuTarget.Words(
            MenuTarget.Verses(setOf(2, 3)).spans(chapter).single(),
            SelectedText(2, 3, "texto")
        )
        assertEquals("Libro inventado 2:2-3", words.reference(chapter))
        assertEquals(listOf(2, 3), words.verses)
    }

    @Test
    fun theAskFieldIsTheReferenceAndASpace() {
        assertEquals("Libro inventado 2:2 ", MenuTarget.Verses(setOf(2)).askField(chapter))
        assertEquals("Libro inventado 2:2-3 ", MenuTarget.Verses(setOf(2, 3)).askField(chapter))
        assertEquals(
            "Libro inventado 2:1, 3-4 ",
            MenuTarget.Verses(setOf(1, 3, 4)).askField(chapter)
        )
        val words = MenuTarget.Words(
            MenuTarget.Verses(setOf(2, 3)).spans(chapter).single(),
            SelectedText(2, 3, "texto")
        )
        assertEquals("Libro inventado 2:2-3 ", words.askField(chapter))
    }
}
