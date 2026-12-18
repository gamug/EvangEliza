package io.github.gamug.evangeliza.ui.reader

import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.reading.Verse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

private val NUMBER_STYLE = SpanStyle(fontWeight = FontWeight.Bold)

class ChapterParagraphTest {
    private val verses = listOf(
        Verse(VerseId(1, 1, 1), "Palabra inventada uno."),
        Verse(VerseId(1, 1, 2), "Segunda frase.")
    )

    private fun build(dropCap: Boolean) =
        buildChapterParagraph(verses, dropCap, NUMBER_STYLE) { "Versículo $it." }

    @Test
    fun theFirstLetterIsCutOutBeforeTheVerseNumber() {
        val paragraph = build(dropCap = true)

        assertEquals("P", paragraph.initial)
        assertEquals("1\u202Falabra inventada uno. 2\u202FSegunda frase. ", paragraph.text.text)
    }

    @Test
    fun withoutADropCapTheTextIsWhole() {
        val paragraph = build(dropCap = false)

        assertNull(paragraph.initial)
        assertEquals("1\u202FPalabra inventada uno. 2\u202FSegunda frase. ", paragraph.text.text)
    }

    @Test
    fun verseStartsPointAtEachNumber() {
        val paragraph = build(dropCap = true)

        assertEquals(setOf(1, 2), paragraph.verseStarts.keys)
        paragraph.verseStarts.forEach { (number, offset) ->
            assertEquals("$number", paragraph.text.text.substring(offset, offset + 1))
        }
    }

    @Test
    fun verseSpansMarkTheNumberTheWordsAndTheEnd() {
        val paragraph = build(dropCap = true)
        val text = paragraph.text.text

        assertEquals(listOf(1, 2), paragraph.verseSpans.map { it.verse })
        val numbers = paragraph.verseSpans.map { it.numberStart }
        assertEquals(paragraph.verseStarts.values.toList(), numbers)
        val words = paragraph.verseSpans.map { text.substring(it.textStart, it.end) }
        assertEquals(listOf("alabra inventada uno.", "Segunda frase."), words)
    }

    @Test
    fun onlyTheNumbersAreStyled() {
        val paragraph = build(dropCap = true)

        assertEquals(
            paragraph.verseStarts.values.map { it to it + 1 },
            paragraph.text.spanStyles.map { it.start to it.end }
        )
    }

    @Test
    fun talkBackReadsTheWholeFirstWord() {
        assertEquals(
            "Versículo 1. Palabra inventada uno. Versículo 2. Segunda frase.",
            build(dropCap = true).accessibleText
        )
    }

    @Test
    fun anOpeningMarkStaysWithTheFirstLetter() {
        val paragraph = buildOpening("¡Frase inventada!")

        assertEquals("¡F", paragraph.initial)
        assertEquals("1\u202Frase inventada! ", paragraph.text.text)
    }

    @Test
    fun aMarkedTitleGetsNoDropCap() {
        val paragraph = buildOpening("<Título inventado> Frase.")

        assertNull(paragraph.initial)
        assertEquals("1\u202F<Título inventado> Frase. ", paragraph.text.text)
    }

    private fun buildOpening(text: String) = buildChapterParagraph(
        listOf(Verse(VerseId(1, 1, 1), text)),
        dropCap = true,
        numberStyle = NUMBER_STYLE
    ) { "Versículo $it." }

    @Test
    fun aRibbonSitsAfterTheNumberAndKeepsVerseOffsets() {
        val plain = build(dropCap = false)
        val ribbon = buildChapterParagraph(verses, false, NUMBER_STYLE, setOf(2)) { "V$it" }

        val second = ribbon.verseSpans[1]

        assertEquals(listOf(second.numberStart + 1), ribbon.ribbons)
        assertEquals(RIBBON_MARK, ribbon.text.text[second.numberStart + 1])
        assertEquals(second.numberStart + 3, second.textStart)
        assertEquals(
            plain.verseSpans[1].end - plain.verseSpans[1].textStart,
            second.end - second.textStart
        )
        assertEquals(plain.verseSpans[0], ribbon.verseSpans[0])
    }

    @Test
    fun copyTextIgnoresTheRibbon() {
        val ribbon = buildChapterParagraph(verses, false, NUMBER_STYLE, setOf(1, 2)) { "V$it" }

        val picked = ribbon.selectedText(TextRange(0, ribbon.text.length))

        assertEquals("Palabra inventada uno. Segunda frase.", picked?.text)
        assertFalse(picked?.text?.contains(RIBBON_MARK) == true)
    }
}
