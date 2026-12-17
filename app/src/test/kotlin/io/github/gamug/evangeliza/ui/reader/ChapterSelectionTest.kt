package io.github.gamug.evangeliza.ui.reader

import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.reading.Verse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChapterSelectionTest {
    private val verses = listOf(
        Verse(VerseId(1, 1, 1), "Palabra inventada uno."),
        Verse(VerseId(1, 1, 2), "Segunda frase hueca."),
        Verse(VerseId(1, 1, 3), "Tercera nota falsa.")
    )

    private fun paragraph(dropCap: Boolean = true) =
        buildChapterParagraph(verses, dropCap, SpanStyle()) { "V$it" }

    private fun ChapterParagraph.offsetOf(word: String) = text.text.indexOf(word)

    @Test
    fun aSelectionInsideOneVerseIsExactlyThoseCharacters() {
        val p = paragraph()
        val start = p.offsetOf("frase")

        val selected = p.selectedText(TextRange(start, start + "frase".length))

        assertEquals(SelectedText(2, 2, "frase"), selected)
    }

    @Test
    fun aSelectionAcrossVersesDropsTheNumbers() {
        val p = paragraph()
        val start = p.offsetOf("uno")
        val end = p.offsetOf("Tercera") + "Tercera".length

        val selected = p.selectedText(TextRange(start, end))

        assertEquals(SelectedText(1, 3, "uno. Segunda frase hueca. Tercera"), selected)
    }

    @Test
    fun aSelectionStartingInsideANumberStartsAtTheWords() {
        val p = paragraph()
        val numberStart = p.verseSpans[1].numberStart
        val end = p.offsetOf("frase") + "frase".length

        val selected = p.selectedText(TextRange(numberStart, end))

        assertEquals(SelectedText(2, 2, "Segunda frase"), selected)
    }

    @Test
    fun theDropCapLetterIsPutBackWhenTheStartIsCovered() {
        val p = paragraph()

        val selected = p.selectedText(TextRange(0, p.offsetOf("inventada") + "inventada".length))

        assertEquals(SelectedText(1, 1, "Palabra inventada"), selected)
    }

    @Test
    fun theDropCapLetterIsNotAddedWhenTheSelectionStartsLater() {
        val p = paragraph()
        val start = p.offsetOf("inventada")

        val selected = p.selectedText(TextRange(start, start + "inventada".length))

        assertEquals("inventada", selected?.text)
    }

    @Test
    fun withoutADropCapTheWholeVerseIsUntouched() {
        val p = paragraph(dropCap = false)

        val selected = p.selectedText(TextRange(0, p.verseSpans[0].end))

        assertEquals(SelectedText(1, 1, "Palabra inventada uno."), selected)
    }

    @Test
    fun numbersAndSpacesOnlyGiveNothing() {
        val p = paragraph()
        val span = p.verseSpans[1]

        assertNull(p.selectedText(TextRange(span.numberStart, span.textStart)))
        assertNull(p.selectedText(TextRange(span.end, p.verseSpans[2].textStart)))
        assertNull(p.selectedText(TextRange(3, 3)))
    }

    @Test
    fun aVerseWhoseNumberIsOnlyTouchedIsNotCounted() {
        val p = paragraph()
        val start = p.offsetOf("Segunda")
        val end = p.verseSpans[2].textStart

        val selected = p.selectedText(TextRange(start, end))

        assertEquals(SelectedText(2, 2, "Segunda frase hueca."), selected)
    }

    @Test
    fun aReversedRangeGivesTheSameText() {
        val p = paragraph()
        val start = p.offsetOf("frase")
        val end = p.offsetOf("hueca") + "hueca".length

        assertEquals(p.selectedText(TextRange(start, end)), p.selectedText(TextRange(end, start)))
    }
}
