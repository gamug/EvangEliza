package io.github.gamug.evangeliza.domain.search

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.text.WordSpan
import io.github.gamug.evangeliza.domain.reading.Verse
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

private class FakeExactTextRepository(private val rows: List<Verse> = emptyList()) :
    ExactTextRepository {
    val calls = mutableListOf<Triple<String, List<String>, Int>>()

    override suspend fun findVerses(
        versionCode: String,
        words: List<String>,
        limit: Int
    ): List<Verse> {
        calls.add(Triple(versionCode, words, limit))
        return rows.take(limit)
    }
}

class SearchExactTextTest {
    private fun verses(count: Int) =
        (1..count).map { Verse(VerseId(1, 1, it), "Y Jesús lloró $it") }

    @Test
    fun blankOrPunctuationOnlyQueryGivesEmptyWithoutAsking() = runTest {
        val repository = FakeExactTextRepository(verses(3))
        val search = SearchExactText(repository)

        assertEquals(ExactSearchResult.EMPTY, search("a", "   ", 5))
        assertEquals(ExactSearchResult.EMPTY, search("a", "¿?!...", 5))
        assertTrue(repository.calls.isEmpty())
    }

    @Test
    fun wordsAreNormalizedAndDistinctAndTheRepositoryIsAskedForOneMore() = runTest {
        val repository = FakeExactTextRepository()
        val search = SearchExactText(repository)

        search("a", "JESÚS lloró, jesus!", 5)

        assertEquals(listOf(Triple("a", listOf("jesus", "lloro"), 6)), repository.calls)
    }

    @Test
    fun cutOffIsTrueOnlyWhenThereIsOneMoreThanTheLimit() = runTest {
        val search = SearchExactText(FakeExactTextRepository(verses(3)))

        val atLimit = search("a", "jesus", 3)
        val overLimit = search("a", "jesus", 2)

        assertFalse(atLimit.cutOff)
        assertEquals(3, atLimit.matches.size)
        assertTrue(overLimit.cutOff)
        assertEquals(2, overLimit.matches.size)
    }

    @Test
    fun matchesCarryTheMarksOfTheVerbatimText() = runTest {
        val search = SearchExactText(FakeExactTextRepository(verses(1)))

        val match = search("a", "jesus LLORO", 5).matches.single()

        assertEquals("a", match.versionCode)
        assertEquals(VerseId(1, 1, 1), match.id)
        assertEquals(listOf(WordSpan(2, 7), WordSpan(8, 13)), match.marks)
    }

    @Test
    fun moreDistinctWordsThanTheLimitGiveTooManyWords() = runTest {
        val repository = FakeExactTextRepository(verses(1))
        val search = SearchExactText(repository)
        val query = (1..ExactSearchLimits.MAX_QUERY_WORDS + 1).joinToString(" ") { "w$it" }

        assertEquals(ExactSearchResult.EMPTY.copy(tooManyWords = true), search("a", query, 5))
        assertTrue(repository.calls.isEmpty())
        assertFalse(search("a", query.substringBeforeLast(' '), 5).tooManyWords)
    }

    @Test
    fun aLimitBelowOneThrows() {
        val search = SearchExactText(FakeExactTextRepository())

        assertThrows(IllegalArgumentException::class.java) { runBlocking { search("a", "x", 0) } }
    }
}
