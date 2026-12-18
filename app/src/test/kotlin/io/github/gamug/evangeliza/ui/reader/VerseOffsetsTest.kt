package io.github.gamug.evangeliza.ui.reader

import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.annotations.TextPoint
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.versionInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VerseOffsetsTest {
    private val verses = listOf(
        Verse(VerseId(1, 2, 1), "Primera frase falsa."),
        Verse(VerseId(1, 2, 2), "Segunda frase falsa."),
        Verse(VerseId(1, 2, 3), "Tercera frase falsa.")
    )
    private val chapter = Chapter(
        version = versionInfo("rvg_2004"),
        book = bookInfo(1, chapterCount = 2, name = "Libro inventado"),
        number = 2,
        verses = verses
    )

    private fun paragraph(dropCap: Boolean = false) =
        buildChapterParagraph(verses, dropCap, SpanStyle()) { "V$it" }

    @Test
    fun verseAtMapsNumberGapWordsAndTrailingSpaceToTheirVerse() {
        val spans = paragraph().verseSpans
        val first = spans[0]

        assertEquals(1, paragraph().verseAt(first.numberStart))
        assertEquals(1, paragraph().verseAt(first.numberStart + 1))
        assertEquals(1, paragraph().verseAt(first.textStart + 3))
        assertEquals(1, paragraph().verseAt(first.end))
        assertEquals(2, paragraph().verseAt(spans[1].numberStart))
    }

    @Test
    fun verseAtPastTheEndIsTheLastVerse() {
        assertEquals(3, paragraph().verseAt(10_000))
        assertNull(buildChapterParagraph(emptyList(), false, SpanStyle()) { "V$it" }.verseAt(0))
    }

    @Test
    fun textSpanOfWholeVersesStartsAtZeroAndEndsAtTextLength() {
        val spans = paragraph().verseSpans

        val span = checkNotNull(
            paragraph().textSpanOf(TextRange(spans[0].numberStart, spans[1].end), chapter)
        )

        assertEquals(TextPoint(1, 0), span.start)
        assertEquals(TextPoint(2, verses[1].text.length), span.end)
        assertEquals("rvg_2004", span.versionCode)
    }

    @Test
    fun textSpanOfVerseOneWithDropCapAddsTheInitialLength() {
        val paragraph = paragraph(dropCap = true)
        val first = paragraph.verseSpans[0]

        val whole = checkNotNull(
            paragraph.textSpanOf(TextRange(first.textStart, first.end), chapter)
        )
        val inside = checkNotNull(
            paragraph.textSpanOf(TextRange(first.textStart + 2, first.textStart + 6), chapter)
        )

        assertEquals(TextPoint(1, 0), whole.start)
        assertEquals(TextPoint(1, verses[0].text.length), whole.end)
        assertEquals(TextPoint(1, 3), inside.start)
        assertEquals(TextPoint(1, 7), inside.end)
    }

    @Test
    fun textSpanStartingInANumberStartsAtThatVerseStart() {
        val spans = paragraph().verseSpans

        val span = checkNotNull(
            paragraph().textSpanOf(TextRange(spans[1].numberStart + 1, spans[2].end), chapter)
        )

        assertEquals(TextPoint(2, 0), span.start)
        assertEquals(TextPoint(3, verses[2].text.length), span.end)
    }

    @Test
    fun textSpanEndingInTheNextNumberEndsAtThePreviousVerseEnd() {
        val spans = paragraph().verseSpans

        val span = checkNotNull(
            paragraph().textSpanOf(
                TextRange(spans[0].textStart + 2, spans[1].numberStart + 1),
                chapter
            )
        )

        assertEquals(TextPoint(1, 2), span.start)
        assertEquals(TextPoint(1, verses[0].text.length), span.end)
    }

    @Test
    fun textSpanOfOnlyNumbersIsNull() {
        val spans = paragraph().verseSpans

        assertNull(
            paragraph().textSpanOf(TextRange(spans[1].numberStart, spans[1].textStart), chapter)
        )
    }
}
