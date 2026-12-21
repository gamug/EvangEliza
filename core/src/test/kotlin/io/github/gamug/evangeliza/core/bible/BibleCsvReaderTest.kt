package io.github.gamug.evangeliza.core.bible

import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

private const val SECRET = "SECRETO"
private const val HEADER = "\"Verse ID\",\"Book Name\",\"Book Number\",Chapter,Verse,Text"
private const val PREAMBLE = "\"Titulo\"\n\n\n\"Licencia\"\n\n$HEADER\n"

/** The line of the first row after [PREAMBLE]. */
private const val FIRST_ROW = 7

class BibleCsvReaderTest {
    @Test
    fun readsTheTitleAndTheLicenseOfTheFullSample() {
        resourceReader("full-sample.csv").use {
            assertEquals("Muestra inventada, no es un texto bíblico", it.header.title)
            assertEquals(
                "Licencia inventada para las pruebas, con una coma",
                it.header.licenseNote
            )
        }
    }

    @Test
    fun readsEveryRowFieldOfTheFullSample() {
        val rows = resourceReader("full-sample.csv").use { it.rows().toList() }

        assertEquals(listOf(7, 8, 9, 10), rows.map { it.line })
        assertEquals(listOf("1-1-1", "1-1-2", "1-2-1", "2-1-1"), rows.map { it.verseId.toString() })
        assertEquals(
            listOf("Primero", "Primero", "Primero", "Segundo Libro"),
            rows.map { it.bookName }
        )
        assertEquals("El niño pintó una canción; ¿quién la oyó?", rows[0].text)
        assertEquals("Dijo \"hola\" [al vecino] y se fue.", rows[1].text)
        assertEquals("La maña\u00ADna llegó temprano.", rows[2].text)
    }

    @Test
    fun readsANewTestamentOnlyFile() {
        val rows = resourceReader("nt-only.csv").use { it.rows().toList() }

        assertEquals(listOf("40-1-1", "40-1-2", "41-1-1"), rows.map { it.verseId.toString() })
        assertEquals("Cuarenta y Uno", rows.last().bookName)
    }

    @Test
    fun acceptsCrlfAndAByteOrderMark() {
        val lf = PREAMBLE + "1,A,1,1,1,\"uno\"\n2,A,1,1,2,dos\n"
        val text = "\uFEFF" + lf.replace("\n", "\r\n")

        reader(text).use {
            assertEquals("Titulo", it.header.title)
            assertEquals(listOf("uno", "dos"), it.rows().map { row -> row.text }.toList())
        }
    }

    @Test
    fun keepsALineBreakInsideAQuotedTextAndCountsIt() {
        val rows =
            reader(PREAMBLE + "1,A,1,1,1,\"uno\ndos\"\n2,A,1,1,2,\"tres\"").use {
                it.rows().toList()
            }

        assertEquals("uno\ndos", rows[0].text)
        assertEquals(FIRST_ROW + 2, rows[1].line)
    }

    @Test
    fun anEmptyInputHasNoTitle() {
        assertError(BibleCsvError.MISSING_TITLE, 1, "")
    }

    @Test
    fun aFileThatStartsWithTheColumnsHasNoTitle() {
        assertError(BibleCsvError.MISSING_TITLE, 1, "$HEADER\n")
    }

    @Test
    fun aMissingLicenseIsReported() {
        assertError(BibleCsvError.MISSING_LICENSE, 2, "\"Titulo\"\n")
        assertError(BibleCsvError.MISSING_LICENSE, 2, "\"Titulo\"\n$HEADER\n")
    }

    @Test
    fun aMissingColumnLineIsReported() {
        assertError(BibleCsvError.MISSING_HEADER, 3, "\"Titulo\"\n\"Licencia\"\n")
    }

    @Test
    fun wrongColumnNamesAreReported() {
        assertError(BibleCsvError.BAD_HEADER, 3, "\"T\"\n\"L\"\nVerse,Text\n")
    }

    @Test
    fun aRowWithTheWrongFieldCountIsReported() {
        assertRowError(BibleCsvError.FIELD_COUNT, "1,A,1,1,\"$SECRET\"")
        assertRowError(BibleCsvError.FIELD_COUNT, "1,A,1,1,1,$SECRET,sobra")
    }

    @Test
    fun aValueThatIsNotAPositiveNumberIsReported() {
        assertRowError(BibleCsvError.BAD_NUMBER, "x,A,1,1,1,$SECRET")
        assertRowError(BibleCsvError.BAD_NUMBER, ",A,1,1,1,$SECRET")
        assertRowError(BibleCsvError.BAD_NUMBER, "1,A,uno,1,1,$SECRET")
        assertRowError(BibleCsvError.BAD_NUMBER, "1,A,1,-1,1,$SECRET")
        assertRowError(BibleCsvError.BAD_NUMBER, "1,A,1,0,1,$SECRET")
        assertRowError(BibleCsvError.BAD_NUMBER, "1,A,1,1,0,$SECRET")
        assertRowError(BibleCsvError.BAD_NUMBER, "1,A,1,1,99999999999,$SECRET")
    }

    @Test
    fun aBookOutsideTheCanonIsReported() {
        assertRowError(BibleCsvError.BOOK_OUT_OF_RANGE, "1,A,0,1,1,$SECRET")
        assertRowError(BibleCsvError.BOOK_OUT_OF_RANGE, "1,A,67,1,1,$SECRET")
    }

    @Test
    fun anEmptyTextIsReported() {
        assertRowError(BibleCsvError.EMPTY_TEXT, "1,A,1,1,1,\"\"")
        assertRowError(BibleCsvError.EMPTY_TEXT, "1,A,1,1,1,\"  \"")
    }

    @Test
    fun aRepeatedOrEarlierVerseIsReported() {
        val first = "1,A,1,2,2,$SECRET\n"

        assertError(
            BibleCsvError.OUT_OF_ORDER,
            FIRST_ROW + 1,
            PREAMBLE + first + "2,A,1,2,2,$SECRET"
        )
        assertError(
            BibleCsvError.OUT_OF_ORDER,
            FIRST_ROW + 1,
            PREAMBLE + first + "2,A,1,1,3,$SECRET"
        )
    }

    @Test
    fun aSecondNameForOneBookIsReported() {
        assertError(
            BibleCsvError.BOOK_NAME_CHANGED,
            FIRST_ROW + 1,
            PREAMBLE + "1,A,1,1,1,$SECRET\n2,B,1,1,2,$SECRET"
        )
    }

    @Test
    fun quotingDefectsAreReported() {
        assertRowError(BibleCsvError.UNTERMINATED_QUOTE, "1,A,1,1,1,\"$SECRET")
        assertRowError(BibleCsvError.TEXT_AFTER_QUOTE, "1,A,1,1,1,\"$SECRET\"x")
        assertRowError(BibleCsvError.QUOTE_IN_UNQUOTED_FIELD, "1,A,1,1,1,x\"$SECRET\"")
    }

    @Test
    fun invalidUtf8IsReportedOnItsOwnLine() {
        val start = (PREAMBLE + "1,A,1,1,1,uno\n2,A,1,1,2,").toByteArray()
        val bytes = start + byteArrayOf(0xC3.toByte(), 0x28)

        val error =
            assertThrows(BibleCsvFormatException::class.java) {
                readAll(BibleCsvReader(ByteArrayInputStream(bytes), "bad"))
            }

        assertEquals(BibleCsvError.INVALID_UTF8, error.reason)
        assertEquals(FIRST_ROW + 1, error.line)
    }

    @Test
    fun aBadHeaderClosesTheInput() {
        var closed = false
        val input =
            object : ByteArrayInputStream(ByteArray(0)) {
                override fun close() {
                    closed = true
                }
            }

        assertThrows(BibleCsvFormatException::class.java) { BibleCsvReader(input, "empty") }

        assertTrue(closed)
    }

    @Test
    fun aFailedHeaderReadClosesTheInput() {
        var closed = false
        val input =
            object : InputStream() {
                override fun read(): Int = throw IOException("broken")

                override fun close() {
                    closed = true
                }
            }

        assertThrows(IOException::class.java) { BibleCsvReader(input, "broken") }

        assertTrue(closed)
    }

    @Test
    fun aBlankBookNameIsReported() {
        assertRowError(BibleCsvError.EMPTY_TEXT, "1, ,1,1,1,$SECRET")
    }

    @Test
    fun theRowsCanBeConsumedOnce() {
        reader(PREAMBLE).use {
            assertEquals(emptyList<BibleCsvRow>(), it.rows().toList())
            assertThrows(IllegalStateException::class.java) { readAll(it) }
        }
    }

    private fun readAll(reader: BibleCsvReader) {
        reader.use { open -> open.rows().forEach { _ -> } }
    }

    private fun assertRowError(reason: BibleCsvError, row: String) =
        assertError(reason, FIRST_ROW, PREAMBLE + row)

    private fun assertError(reason: BibleCsvError, line: Int, text: String) {
        val error =
            assertThrows(BibleCsvFormatException::class.java) {
                readAll(reader(text))
            }

        assertEquals(reason, error.reason)
        assertEquals(line, error.line)
        assertEquals("inline", error.source)
        assertFalse(error.message.orEmpty().contains(SECRET))
    }

    private fun reader(text: String) =
        BibleCsvReader(ByteArrayInputStream(text.toByteArray()), "inline")

    private fun resourceReader(name: String): BibleCsvReader {
        val input: InputStream = checkNotNull(javaClass.getResourceAsStream("/bible/$name"))
        return BibleCsvReader(input, name)
    }
}
