package io.github.gamug.evangeliza.core.text.spelling

import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class OldSpellingMapParserTest {
    private fun assertRejected(text: String, reason: OldSpellingMapError, line: Int) {
        try {
            OldSpellingMapParser.parse(text)
            fail("expected $reason")
        } catch (e: OldSpellingMapException) {
            assertEquals(reason, e.reason)
            assertEquals(line, e.line)
        }
    }

    @Test
    fun windowsLineEndsAreAccepted() {
        val map = OldSpellingMapParser.parse("# note\r\naa\tbb\r\ncc\tdd\r\n")

        assertEquals(mapOf("aa" to "bb", "cc" to "dd"), map)
    }

    @Test
    fun parsesPairsAndSkipsComments() {
        val map = OldSpellingMapParser.parse("# note\naa\tbb\n# more\ncc\tdd\n")

        assertEquals(mapOf("aa" to "bb", "cc" to "dd"), map)
    }

    @Test
    fun aHeaderOnlyOrEmptyFileIsEmpty() {
        assertEquals(emptyMap<String, String>(), OldSpellingMapParser.parse("# note\n"))
        assertEquals(emptyMap<String, String>(), OldSpellingMapParser.parse(""))
    }

    @Test
    fun rejectsEachDefectWithItsLine() {
        assertRejected("aa\tbb\ncc\n", OldSpellingMapError.FIELD_COUNT, 2)
        assertRejected("aa\tbb\tcc\n", OldSpellingMapError.FIELD_COUNT, 1)
        assertRejected("# c\n\t\n", OldSpellingMapError.BLANK, 2)
        assertRejected("aa\t\n", OldSpellingMapError.BLANK, 1)
        assertRejected("Aa\tbb\n", OldSpellingMapError.NOT_NORMALIZED, 1)
        assertRejected("aa\tbb\ncc\tdé\n", OldSpellingMapError.NOT_NORMALIZED, 2)
        assertRejected("aa bb\tcc\n", OldSpellingMapError.MULTI_WORD, 1)
        assertRejected("aa\tbb\ncc\tcc\n", OldSpellingMapError.IDENTITY, 2)
        assertRejected("aa\tbb\naa\tcc\n", OldSpellingMapError.DUPLICATE, 2)
        assertRejected("aa\tbb\ncc\tdd\nbb\tee\n", OldSpellingMapError.UNSORTED, 3)
        assertRejected("aa\tbb\nbb\tcc\n", OldSpellingMapError.CHAIN, 1)
    }
}
