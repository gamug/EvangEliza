package io.github.gamug.evangeliza.ui.reader

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.bible.testamentOf
import io.github.gamug.evangeliza.domain.bible.Coverage
import io.github.gamug.evangeliza.domain.reading.BookInfo
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PassageSharingTest {
    private val chapter = Chapter(
        version = VersionInfo("rvg_2004", "Versión inventada", Coverage.FULL),
        book = BookInfo(1, "Libro inventado", testamentOf(1), 2),
        number = 2,
        verses = listOf(Verse(VerseId(1, 2, 1), "Frase inventada uno."))
    )

    @Test
    fun aRangeOfVersesGivesTwoLinesWithTheShortVersion() {
        val text = passageText(chapter, SelectedText(3, 5, "Una frase falsa. Otra frase falsa."))

        assertEquals("Una frase falsa. Otra frase falsa.\nLibro inventado 2:3-5 (RVG 2004)", text)
    }

    @Test
    fun oneVerseShowsTheVerseAlone() {
        val text = passageText(chapter, SelectedText(7, 7, "Una frase falsa."))

        assertEquals("Una frase falsa.\nLibro inventado 2:7 (RVG 2004)", text)
    }

    @Test
    fun theAppConfirmsACopyOnlyBeforeAndroid13() {
        assertTrue(showsCopiedNotice(26))
        assertTrue(showsCopiedNotice(32))
        assertFalse(showsCopiedNotice(33))
        assertFalse(showsCopiedNotice(36))
    }

    @Test
    fun aSelectionIsOneVerseOnlyWhenItStartsAndEndsInTheSame() {
        assertTrue(SelectedText(3, 3, "texto").isOneVerse)
        assertFalse(SelectedText(3, 4, "texto").isOneVerse)
    }

    private val longer = chapter.copy(
        verses = listOf(
            Verse(VerseId(1, 2, 1), "Frase inventada uno."),
            Verse(VerseId(1, 2, 2), "Frase inventada dos."),
            Verse(VerseId(1, 2, 3), "Frase inventada tres."),
            Verse(VerseId(1, 2, 4), "Frase inventada cuatro.")
        )
    )

    @Test
    fun versesTextJoinsRunsWithEllipsisAndCommas() {
        val text = versesText(longer, setOf(4, 1, 2))

        assertEquals(
            "Frase inventada uno. Frase inventada dos. … Frase inventada cuatro.\n" +
                "Libro inventado 2:1-2, 4 (RVG 2004)",
            text
        )
    }

    @Test
    fun versesTextKeepsTheInitialOfVerseOne() {
        assertEquals(
            "Frase inventada uno.\nLibro inventado 2:1 (RVG 2004)",
            versesText(longer, setOf(1))
        )
    }
}
