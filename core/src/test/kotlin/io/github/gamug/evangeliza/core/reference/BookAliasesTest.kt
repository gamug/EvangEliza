package io.github.gamug.evangeliza.core.reference

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

private const val BOOKS = 66

class BookAliasesTest {
    private fun fullTable(extra: String = ""): String =
        (1..BOOKS).joinToString("\n", postfix = "\n$extra") { "$it\tLibro$it" }

    private fun rejection(text: String): BookAliasesException {
        try {
            BookAliases.parse(text)
        } catch (e: BookAliasesException) {
            return e
        }
        fail("the table was accepted")
        error("unreachable")
    }

    @Test
    fun theResourceNamesAllSixtySixBooksAndNoKeyTwice() {
        val keys = BookAliases.keys

        assertEquals((1..BOOKS).toSet(), keys.values.toSet())
        assertTrue(keys.keys.none { it.isEmpty() || it.all { c -> c.isDigit() } })
    }

    @Test
    fun theApprovedAmbiguitiesResolveAsDecided() {
        val keys = BookAliases.keys

        assertEquals(43, keys["jn"])
        assertEquals(32, keys["jon"])
        assertEquals(65, keys["jud"])
        assertEquals(7, keys["jue"])
        assertEquals(50, keys["fil"])
        assertEquals(57, keys["flm"])
        assertEquals(62, keys["1jn"])
        assertEquals(null, keys["es"])
        assertEquals(null, keys["na"])
        assertEquals(null, keys["ag"])
        assertEquals(null, keys["jdt"])
        assertEquals(null, keys["mar"])
    }

    @Test
    fun crlfLineEndsAreAccepted() {
        val crlf = fullTable("1\tGénesis\n").replace("\n", "\r\n")

        assertEquals(BookAliases.parse(fullTable("1\tGénesis\n")), BookAliases.parse(crlf))
    }

    @Test
    fun commentsAndBlankLinesAreSkipped() {
        val keys = BookAliases.parse("# a comment\n\n" + fullTable())

        assertEquals(BOOKS, keys.size)
    }

    @Test
    fun aKeyOfTwoBooksIsRejectedWithItsLine() {
        val error = rejection(fullTable("2\tLibro1\n"))

        assertEquals(BookAliasesError.KEY_OF_TWO_BOOKS, error.reason)
        assertEquals(BOOKS + 1, error.line)
    }

    @Test
    fun aKeyRepeatedForTheSameBookIsHarmless() {
        assertEquals(BOOKS, BookAliases.parse(fullTable("1\tLibro1\n1\tLIBRO 1\n")).size)
    }

    @Test
    fun aMissingBookIsRejected() {
        val text = (1 until BOOKS).joinToString("\n") { "$it\tLibro$it" }

        assertEquals(BookAliasesError.BOOK_WITHOUT_ALIAS, rejection(text).reason)
    }

    @Test
    fun anEmptyOrDigitOnlyKeyIsRejected() {
        assertEquals(BookAliasesError.EMPTY_KEY, rejection(fullTable("1\t . \n")).reason)
        assertEquals(BookAliasesError.DIGITS_ONLY_KEY, rejection(fullTable("1\t12\n")).reason)
    }

    @Test
    fun aBadLineIsRejected() {
        assertEquals(BookAliasesError.FIELD_COUNT, rejection(fullTable("1 Gen\n")).reason)
        assertEquals(BookAliasesError.BOOK_NUMBER, rejection(fullTable("67\tGen\n")).reason)
        assertEquals(BookAliasesError.BOOK_NUMBER, rejection(fullTable("x\tGen\n")).reason)
    }
}
