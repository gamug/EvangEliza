package io.github.gamug.evangeliza.ui.reader

import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import io.github.gamug.evangeliza.domain.annotations.HighlightColor
import io.github.gamug.evangeliza.domain.annotations.HighlightPiece
import io.github.gamug.evangeliza.ui.reader.menu.chapterMarks
import io.github.gamug.evangeliza.ui.reader.menu.markChapter
import io.github.gamug.evangeliza.ui.reader.menu.noteOver
import io.github.gamug.evangeliza.ui.reader.menu.verseMarks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkPaintTest {
    private val chapter = markChapter()

    private fun paragraph(dropCap: Boolean = false) =
        buildChapterParagraph(chapter.verses, dropCap, SpanStyle()) { "V$it" }

    private fun piece(start: Int, end: Int, whole: Boolean) =
        HighlightPiece(1, HighlightColor.YELLOW, start, end, whole)

    @Test
    fun exactPieceInItsVersionPaintsOnlyTheWords() {
        val paragraph = paragraph()
        val marks = chapterMarks(mapOf(2 to verseMarks(highlights = listOf(piece(3, 8, false)))))

        val paints = paragraph.markPaints(marks)

        val span = paragraph.verseSpans[1]
        assertEquals(1, paints.size)
        assertEquals(
            PaintRange(TextRange(span.textStart + 3, span.textStart + 8), coversInitial = false),
            paints.single().range
        )
    }

    @Test
    fun wholeVersePieceSkipsTheNumber() {
        val paragraph = paragraph()
        val length = chapter.verses[2].text.length
        val marks =
            chapterMarks(mapOf(3 to verseMarks(highlights = listOf(piece(0, length, true)))))

        val range = paragraph.markPaints(marks).single().range.range

        val span = paragraph.verseSpans[2]
        assertEquals(span.textStart, range.start)
        assertEquals(span.end, range.end)
        assertTrue(range.start > span.numberStart)
    }

    @Test
    fun pieceInsideTheInitialCoversTheInitial() {
        val paragraph = paragraph(dropCap = true)
        val first = paragraph.verseSpans[0]

        val inside = paragraph.paintRangeOf(1, 0, 1)
        val across = paragraph.paintRangeOf(1, 0, 6)
        val after = paragraph.paintRangeOf(1, 3, 6)

        assertEquals(PaintRange(TextRange(first.textStart, first.textStart), true), inside)
        assertEquals(PaintRange(TextRange(first.textStart, first.textStart + 5), true), across)
        assertEquals(
            PaintRange(TextRange(first.textStart + 2, first.textStart + 5), false),
            after
        )
        assertEquals(null, paragraph.paintRangeOf(9, 0, 3))
    }

    @Test
    fun paintRangeRoundTripsTextSpanOf() {
        listOf(false, true).forEach { dropCap ->
            val paragraph = paragraph(dropCap)
            paragraph.verseSpans.forEach { span ->
                (span.textStart until span.end).forEach { offset ->
                    val words = paragraph.textSpanOf(TextRange(offset, offset + 1), chapter)
                    assertNotNull(words)
                    val back = paragraph.paintRangeOf(
                        words!!.start.verse,
                        words.start.offset,
                        words.end.offset
                    )
                    assertEquals(TextRange(offset, offset + 1), back?.range)
                }
            }
        }
    }

    @Test
    fun fadePlanSplitsKeptAddedRemoved() {
        val a = PaintedMark(PaintRange(TextRange(1, 3), false), HighlightColor.YELLOW)
        val b = PaintedMark(PaintRange(TextRange(5, 8), false), HighlightColor.GREEN)
        val c = PaintedMark(PaintRange(TextRange(9, 12), false), HighlightColor.BLUE)

        val plan = fadePlan(old = listOf(a, b), new = listOf(b, c))

        assertEquals(listOf(b), plan.kept)
        assertEquals(listOf(c), plan.added)
        assertEquals(listOf(a), plan.removed)
    }

    @Test
    fun noteDotGoesOnTheFirstVerse() {
        val marks = chapterMarks(
            emptyMap(),
            notes = listOf(noteOver(1, first = 2, last = 3), noteOver(2, first = 4, last = 4))
        )

        assertEquals(setOf(2, 4), noteDotVerses(marks))
        assertEquals(emptySet<Int>(), noteDotVerses(null))
        assertEquals(emptyList<PaintedMark>(), paragraph().markPaints(null))
    }
}
