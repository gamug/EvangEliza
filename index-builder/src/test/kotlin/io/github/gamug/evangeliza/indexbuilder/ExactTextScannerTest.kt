package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.bible.BibleCsvRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ExactTextScannerTest {
    private val manyWords = (1..33).map { "w$it" }

    private val texts =
        listOf(
            "El amor vence al miedo",
            "Los amores pasan, el miedo queda",
            "El Niño canta; el AMOR vuelve.",
            "Un nino pequeño llega",
            "¡Amór eterno!",
            manyWords.joinToString(" ")
        )

    private val scanner =
        ExactTextScanner(
            texts.mapIndexed { i, text -> BibleCsvRow(i + 1, "Libro", vid(1, 1, i + 1), text) }
        )

    private fun found(query: String, limit: Int = 100) =
        scanner.matches(query, limit).map { it.verse }

    @Test
    fun everyWordIsRequiredInAnyOrder() {
        assertEquals(listOf(1), found("miedo amor"))
        assertEquals(listOf(1), found("amor miedo"))
    }

    @Test
    fun onlyWholeWordsMatch() {
        assertEquals(listOf(1, 3, 5), found("amor"))
        assertEquals(listOf(2), found("amores"))
    }

    @Test
    fun caseAccentsAndPunctuationAreNormalized() {
        assertEquals(listOf(1, 3, 5), found("¡AMÓR!"))
    }

    @Test
    fun enyeIsNotN() {
        assertEquals(listOf(4), found("nino"))
        assertEquals(listOf(3), found("niño"))
    }

    @Test
    fun repeatedQueryWordsCountOnce() {
        assertEquals(found("amor"), found("amor amor AMOR"))
    }

    @Test
    fun anEmptyOrPunctuationOnlyQueryMatchesNothing() {
        assertEquals(emptyList<Int>(), found(""))
        assertEquals(emptyList<Int>(), found(" ¿?! "))
    }

    @Test
    fun moreThan32DistinctWordsMatchNothing() {
        assertEquals(listOf(6), found(manyWords.take(32).joinToString(" ")))
        assertEquals(emptyList<Int>(), found(manyWords.joinToString(" ")))
    }

    @Test
    fun matchesComeInBibleOrderAndStopAtTheLimit() {
        assertEquals(listOf(1, 2, 3), found("el"))
        assertEquals(listOf(1, 2), found("el", limit = 2))
    }

    @Test
    fun aLimitBelowOneIsRejected() {
        assertThrows(IllegalArgumentException::class.java) { scanner.matches("amor", 0) }
    }

    @Test
    fun exposesTheVerseIdsAndCount() {
        assertEquals(texts.size, scanner.size)
        assertEquals(texts.indices.map { vid(1, 1, it + 1) }.toSet(), scanner.verseIds)
    }
}
