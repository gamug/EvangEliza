package io.github.gamug.evangeliza.ui.reader

import io.github.gamug.evangeliza.domain.annotations.HighlightColor
import io.github.gamug.evangeliza.ui.reader.menu.chapterMarks
import io.github.gamug.evangeliza.ui.reader.menu.markChapter
import io.github.gamug.evangeliza.ui.reader.menu.piece
import io.github.gamug.evangeliza.ui.reader.menu.verseMarks
import org.junit.Assert.assertEquals
import org.junit.Test

class SpokenChapterTest {
    private val words = SpokenWords(
        label = { "V$it." },
        highlighted = { "Resaltado en ${it.code}." },
        bookmarked = "Guardado.",
        note = "Con nota.",
        selected = "Seleccionado."
    )
    private val verses = markChapter().verses.take(2)

    @Test
    fun marksFollowTheTextInOrderHighlightBookmarkNoteSelected() {
        val marks = chapterMarks(
            mapOf(
                1 to verseMarks(
                    bookmarked = true,
                    highlights = listOf(
                        piece(HighlightColor.YELLOW, id = 1),
                        piece(HighlightColor.GREEN, id = 2)
                    ),
                    notes = listOf(7)
                )
            )
        )

        val spoken = spokenChapter(verses, marks, setOf(1), words)

        assertEquals(
            "V1. Primera frase falsa. Resaltado en green. Guardado. Con nota. Seleccionado. " +
                "V2. Segunda frase falsa.",
            spoken
        )
    }

    @Test
    fun aVerseWithoutMarksIsOnlyItsLabelAndText() {
        assertEquals(
            "V1. Primera frase falsa. V2. Segunda frase falsa. Seleccionado.",
            spokenChapter(verses, null, setOf(2), words)
        )
    }
}
