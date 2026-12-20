package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.bible.VerseId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchQuerySetRangeTest {
    private fun ids(field: String): List<VerseId> =
        SearchQuerySetParser.parse("consulta\t$field\n").single().expected

    private fun assertRejected(field: String, reason: QuerySetError): QuerySetException {
        val error =
            assertThrows(QuerySetException::class.java) {
                SearchQuerySetParser.parse("consulta\t$field\n")
            }
        assertEquals(reason, error.reason)
        assertEquals(1, error.line)
        return error
    }

    @Test
    fun rangeExpandsInOrder() {
        assertEquals(listOf(VerseId(2, 3, 4), VerseId(2, 3, 5), VerseId(2, 3, 6)), ids("2-3-4..6"))
    }

    @Test
    fun rangeAndSingleIdsShareALine() {
        assertEquals(
            listOf(VerseId(1, 1, 9), VerseId(2, 3, 4), VerseId(2, 3, 5), VerseId(5, 6, 7)),
            ids("1-1-9;2-3-4..5;5-6-7")
        )
    }

    @Test
    fun singleVerseRangeGivesOneId() {
        assertEquals(listOf(VerseId(1, 1, 5)), ids("1-1-5..5"))
    }

    @Test
    fun reversedRangeIsRejected() {
        assertRejected("1-1-5..3", QuerySetError.BAD_RANGE)
    }

    @Test
    fun nonNumericEndIsRejected() {
        assertRejected("1-1-1..x", QuerySetError.BAD_RANGE)
    }

    @Test
    fun emptyEndIsRejected() {
        assertRejected("1-1-1..", QuerySetError.BAD_RANGE)
    }

    @Test
    fun thirdSeparatorIsRejected() {
        assertRejected("1-1-1..2..3", QuerySetError.BAD_RANGE)
    }

    @Test
    fun zeroEndIsRejected() {
        assertRejected("1-1-1..0", QuerySetError.BAD_RANGE)
    }

    @Test
    fun badLeftSideIsRejected() {
        val error = assertRejected("67-1-1..3", QuerySetError.BAD_ID)

        assertTrue(error.cause is IllegalArgumentException)
    }

    @Test
    fun rangeOverlappingASingleIdIsRejected() {
        assertRejected("1-1-1..3;1-1-2", QuerySetError.DUPLICATE_ID)
    }

    @Test
    fun overlappingRangesAreRejected() {
        assertRejected("1-1-1..3;1-1-3..5", QuerySetError.DUPLICATE_ID)
    }
}
