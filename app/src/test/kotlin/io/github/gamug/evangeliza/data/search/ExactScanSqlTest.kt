package io.github.gamug.evangeliza.data.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ExactScanSqlTest {
    @Test
    fun sqlForOneWord() {
        assertEquals(
            "SELECT book, chapter, verse, text FROM verse WHERE version_code = ? " +
                "AND instr(' ' || normalized_text || ' ', ?) > 0 ORDER BY book, chapter, verse LIMIT ?",
            exactScanSql(1)
        )
    }

    @Test
    fun sqlForThreeWordsHasOneConditionEach() {
        val sql = exactScanSql(3)

        assertEquals(3, sql.split("instr(").size - 1)
        assertEquals(5, sql.count { it == '?' })
        assertEquals(true, sql.endsWith(" ORDER BY book, chapter, verse LIMIT ?"))
    }

    @Test
    fun sqlNeedsAtLeastOneWord() {
        assertThrows(IllegalArgumentException::class.java) { exactScanSql(0) }
    }

    @Test
    fun aWordWithASpaceOrAPercentIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            exactScanQuery("a", listOf("dos palabras"), 5)
        }
        assertThrows(IllegalArgumentException::class.java) {
            exactScanQuery("a", listOf("100%"), 5)
        }
        assertThrows(IllegalArgumentException::class.java) {
            exactScanQuery("a", listOf("x", ""), 5)
        }
    }

    @Test
    fun wordsWithLettersAndDigitsAreAccepted() {
        val query = exactScanQuery("a", listOf("jesus", "ñandu", "12"), 5)

        assertEquals(exactScanSql(3), query.sql)
    }
}
