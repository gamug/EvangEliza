package io.github.gamug.evangeliza.indexbuilder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchQuerySetParserErrorsTest {
    private fun assertRejected(text: String, reason: QuerySetError, line: Int): QuerySetException {
        val error =
            assertThrows(QuerySetException::class.java) { SearchQuerySetParser.parse(text) }
        assertEquals(reason, error.reason)
        assertEquals(line, error.line)
        return error
    }

    @Test
    fun oneFieldIsRejected() {
        assertRejected("consulta uno\n", QuerySetError.FIELD_COUNT, 1)
    }

    @Test
    fun threeFieldsAreRejected() {
        assertRejected("consulta uno\t1-1-1\textra\n", QuerySetError.FIELD_COUNT, 1)
    }

    @Test
    fun emptyLineBetweenEntriesIsRejected() {
        assertRejected(
            "consulta uno\t1-1-1\n\nconsulta dos\t1-1-2\n",
            QuerySetError.FIELD_COUNT,
            2
        )
    }

    @Test
    fun blankQueryIsRejected() {
        assertRejected(" \t1-1-1\n", QuerySetError.BLANK_QUERY, 1)
    }

    @Test
    fun paddedQueryIsRejected() {
        assertRejected("consulta \t1-1-1\n", QuerySetError.PADDED_QUERY, 1)
    }

    @Test
    fun duplicateQueryIsRejectedAtTheLaterLine() {
        assertRejected(
            "consulta uno\t1-1-1\nconsulta uno\t1-1-2\n",
            QuerySetError.DUPLICATE_QUERY,
            2
        )
    }

    @Test
    fun commentsOnlyIsEmptySet() {
        assertRejected("# only a comment\n", QuerySetError.EMPTY_SET, 0)
    }

    @Test
    fun errorCarriesNoCauseForStructuralFailures() {
        val error = assertRejected("consulta uno\n", QuerySetError.FIELD_COUNT, 1)

        assertTrue(error.cause == null)
    }
}
