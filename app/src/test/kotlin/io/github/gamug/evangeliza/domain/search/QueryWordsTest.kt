package io.github.gamug.evangeliza.domain.search

import org.junit.Assert.assertEquals
import org.junit.Test

class QueryWordsTest {
    @Test
    fun theWordsAreNormalisedDistinctAndInTheOrderTheyAreWritten() {
        assertEquals(listOf("jesus", "lloro"), QueryWords.of("  Jesús  LLORÓ jesus "))
    }

    @Test
    fun aQueryWithoutLettersHasNoWords() {
        assertEquals(emptyList<String>(), QueryWords.of("   "))
    }
}
