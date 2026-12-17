package io.github.gamug.evangeliza.core.bible

import java.io.StringReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class CsvScannerTest {
    @Test
    fun splitsFieldsAndUnescapesQuotes() {
        val scanner = scanner("a,\"b,\"\"c\"\"\",,\"\"\n")

        assertEquals(CsvRecord(1, listOf("a", "b,\"c\"", "", "")), scanner.nextRecord())
        assertNull(scanner.nextRecord())
    }

    @Test
    fun skipsBlankLinesAndKeepsLineNumbers() {
        val scanner = scanner("\n\r\na\r\n\n\"\"\nb")

        assertEquals(CsvRecord(3, listOf("a")), scanner.nextRecord())
        assertEquals(CsvRecord(5, listOf("")), scanner.nextRecord())
        assertEquals(CsvRecord(6, listOf("b")), scanner.nextRecord())
        assertNull(scanner.nextRecord())
    }

    @Test
    fun aTrailingCommaEndsWithAnEmptyField() {
        assertEquals(listOf("a", ""), scanner("a,").nextRecord()?.fields)
    }

    @Test
    fun aLoneCarriageReturnIsPartOfTheField() {
        assertEquals(listOf("a\rb", "c\r"), scanner("a\rb,c\r").nextRecord()?.fields)
    }

    @Test
    fun aQuotedFieldMayEndARecordBeforeCrlf() {
        val scanner = scanner("\"a\"\r\n\"b\"")

        assertEquals(CsvRecord(1, listOf("a")), scanner.nextRecord())
        assertEquals(CsvRecord(2, listOf("b")), scanner.nextRecord())
    }

    @Test
    fun anUnterminatedQuoteNamesTheLineWhereItOpened() {
        val error =
            assertThrows(BibleCsvFormatException::class.java) {
                scanner("a\n\"b\nc\n").apply { nextRecord() }.nextRecord()
            }

        assertEquals(BibleCsvError.UNTERMINATED_QUOTE, error.reason)
        assertEquals(2, error.line)
    }

    private fun scanner(text: String) = CsvScanner(StringReader(text), "inline")
}
