package io.github.gamug.evangeliza.core.text

import org.junit.Assert.assertEquals
import org.junit.Test

class WordMarkerTest {
    @Test
    fun accentedAndCapitalizedWordsAreMarked() {
        val text = "Fué AMOR, á casa"

        assertEquals(listOf(WordSpan(0, 3)), WordMarker.marks(text, setOf("fue")))
        assertEquals(listOf(WordSpan(4, 8)), WordMarker.marks(text, setOf("amor")))
        assertEquals(listOf(WordSpan(10, 11)), WordMarker.marks(text, setOf("a")))
    }

    @Test
    fun aLongerWordIsNotMarked() {
        assertEquals(emptyList<WordSpan>(), WordMarker.marks("el amorreo", setOf("amor")))
    }

    @Test
    fun aWordWrittenWithAnOldSpellingIsMarkedForItsModernForm() {
        assertEquals(listOf(WordSpan(3, 7)), WordMarker.marks("el zelo", setOf("celo")))
    }

    @Test
    fun everyOccurrenceIsMarkedInTextOrder() {
        assertEquals(
            listOf(WordSpan(0, 3), WordSpan(10, 13)),
            WordMarker.marks("sol y luz sol", setOf("sol"))
        )
    }

    @Test
    fun noWordsGiveNoMarks() {
        assertEquals(emptyList<WordSpan>(), WordMarker.marks("sol y luz", emptySet()))
    }
}
