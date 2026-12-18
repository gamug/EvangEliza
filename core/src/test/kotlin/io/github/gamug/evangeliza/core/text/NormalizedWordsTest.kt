package io.github.gamug.evangeliza.core.text

import org.junit.Assert.assertEquals
import org.junit.Test

class NormalizedWordsTest {
    @Test
    fun spansPointIntoTheVerbatimTextAndPunctuationSeparates() {
        val text = "¡Hola, mundo 12!"

        val words = NormalizedWords.of(text)

        assertEquals(listOf("hola", "mundo", "12"), words.map { it.form })
        assertEquals(
            listOf("Hola", "mundo", "12"),
            words.map { text.substring(it.span.start, it.span.end) }
        )
    }

    @Test
    fun decomposedMarksStayInsideTheirWord() {
        val text = "an\u0303o fue\u0301 ya"

        val words = NormalizedWords.of(text)

        assertEquals(listOf("año", "fue", "ya"), words.map { it.form })
        assertEquals(WordSpan(0, 4), words[0].span)
        assertEquals(WordSpan(5, 9), words[1].span)
    }

    @Test
    fun softHyphenInsideAWordDoesNotSplitIt() {
        val words = NormalizedWords.of("amo\u00ADr dulce")

        assertEquals(listOf("amor", "dulce"), words.map { it.form })
        assertEquals(WordSpan(0, 5), words[0].span)
    }

    @Test
    fun surrogatePairLettersCountAsTwoUnits() {
        // U+1D41A is a mathematical bold letter (a letter, two UTF-16 units).
        val text = "\uD835\uDC1A b"

        val words = NormalizedWords.of(text)

        assertEquals(2, words.size)
        assertEquals(WordSpan(0, 2), words[0].span)
        assertEquals(WordSpan(3, 4), words[1].span)
    }

    @Test
    fun runsWithAnEmptyFormAreSkipped() {
        assertEquals(emptyList<NormalizedWord>(), NormalizedWords.of("\u0301 ... \u00AD"))
        assertEquals(emptyList<NormalizedWord>(), NormalizedWords.of(""))
    }

    @Test
    fun joinedFormsEqualTheNormalizedText() {
        val texts = listOf(
            "Y Jesús lloró.",
            "Zelo y fué; ¿AMOR? 7-8 an\u0303o ñandú",
            "  --  ",
            "ca\u0301fe\u00AD s\u00ED",
            "a\u0301 b, c"
        )
        for (text in texts) {
            val joined = NormalizedWords.of(text).map {
                it.form
            }.filter { it.isNotEmpty() }.joinToString(" ")
            assertEquals(text, TextNormalizer.normalize(text), joined)
        }
    }

    @Test
    fun theOldSpellingMapIsApplied() {
        assertEquals(listOf("celo"), NormalizedWords.of("Zelo").map { it.form })
    }
}
