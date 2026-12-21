package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.bible.VerseId
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchQuerySetTest {
    private fun committed(): List<EvalQuery> {
        val text =
            javaClass.getResource("/eval/search-queries-es.tsv")!!.readText(Charsets.UTF_8)
        return SearchQuerySetParser.parse(text)
    }

    @Test
    fun committedSetParses() {
        val queries = committed()

        assertEquals(40, queries.size)
        assertEquals("El perdón de los enemigos", queries[0].query)
        val expectedFirst =
            (43..48).map { VerseId(40, 5, it) } +
                (27..36).map { VerseId(42, 6, it) } +
                (14..21).map { VerseId(45, 12, it) }
        assertEquals(24, queries[0].expected.size)
        assertEquals(expectedFirst, queries[0].expected)
        val tears = queries.single { it.query == "Jesús lloró" }
        assertEquals(6, tears.expected.size)
        assertEquals(VerseId(43, 11, 33), tears.expected.first())
        assertEquals(VerseId(43, 11, 38), tears.expected.last())
        assertTrue(VerseId(43, 11, 35) in tears.expected)
        assertEquals(queries.size, queries.map { it.query }.toSet().size)
        assertTrue(queries.none { it.query.isBlank() })
        assertTrue(queries.all { it.expected.isNotEmpty() })
        assertEquals(506, queries.sumOf { it.expected.size })
    }

    @Test
    fun everyApprovedQueryIsAParityQuery() {
        val parity =
            File(System.getProperty("evangeliza.parityQueries"))
                .readLines(Charsets.UTF_8)
                .toSet()

        val missing = committed().map { it.query }.filter { it !in parity }

        assertTrue("queries missing from parity-queries.txt: $missing", missing.isEmpty())
    }

    @Test
    fun commentsAreSkippedAndLinesCounted() {
        val queries = SearchQuerySetParser.parse("# note\nconsulta uno\t1-1-1\n")

        assertEquals(listOf(EvalQuery("consulta uno", listOf(VerseId(1, 1, 1)), 2)), queries)
    }

    @Test
    fun crlfIsAccepted() {
        val queries =
            SearchQuerySetParser.parse("consulta uno\t1-1-1\r\nconsulta dos\t2-3-4;5-6-7\r\n")

        assertEquals(listOf("consulta uno", "consulta dos"), queries.map { it.query })
        assertEquals(listOf(1, 2), queries.map { it.line })
        assertEquals(listOf(VerseId(2, 3, 4), VerseId(5, 6, 7)), queries[1].expected)
    }

    @Test
    fun textWithoutTrailingNewlineIsAccepted() {
        val queries = SearchQuerySetParser.parse("consulta uno\t1-1-1")

        assertEquals(1, queries.size)
    }
}
