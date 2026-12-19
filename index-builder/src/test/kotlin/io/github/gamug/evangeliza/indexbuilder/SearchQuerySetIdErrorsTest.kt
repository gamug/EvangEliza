package io.github.gamug.evangeliza.indexbuilder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchQuerySetIdErrorsTest {
    private fun assertRejected(text: String, reason: QuerySetError): QuerySetException {
        val error =
            assertThrows(QuerySetException::class.java) { SearchQuerySetParser.parse(text) }
        assertEquals(reason, error.reason)
        assertEquals(1, error.line)
        return error
    }

    @Test
    fun emptyIdFieldIsRejected() {
        assertRejected("consulta\t\n", QuerySetError.NO_IDS)
    }

    @Test
    fun emptyIdPartIsRejected() {
        val error = assertRejected("consulta\t1-1-1;\n", QuerySetError.BAD_ID)

        assertTrue(error.cause is IllegalArgumentException)
    }

    @Test
    fun incompleteIdIsRejected() {
        assertRejected("consulta\t43-11\n", QuerySetError.BAD_ID)
    }

    @Test
    fun bookOutOfRangeIsRejected() {
        val error = assertRejected("consulta\t67-1-1\n", QuerySetError.BAD_ID)

        assertTrue(error.cause is IllegalArgumentException)
    }

    @Test
    fun duplicateIdOnALineIsRejected() {
        assertRejected("consulta\t1-1-1;1-1-1\n", QuerySetError.DUPLICATE_ID)
    }
}
