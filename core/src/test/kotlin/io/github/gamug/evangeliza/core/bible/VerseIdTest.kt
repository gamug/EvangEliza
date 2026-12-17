package io.github.gamug.evangeliza.core.bible

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class VerseIdTest {
    @Test
    fun writesAndParsesTheCanonicalForm() {
        val id = VerseId(43, 11, 35)

        assertEquals("43-11-35", id.toString())
        assertEquals(id, VerseId.parse("43-11-35"))
    }

    @Test
    fun rejectsEveryOtherForm() {
        val invalid =
            listOf(
                "",
                "1-1",
                "1-1-1-1",
                "01-1-1",
                "1-0-1",
                "1-1-0",
                "0-1-1",
                "67-1-1",
                " 1-1-1",
                "1-1-x",
                "1-1-99999999999"
            )

        for (value in invalid) {
            assertThrows(value, IllegalArgumentException::class.java) { VerseId.parse(value) }
        }
    }

    @Test
    fun rejectsNumbersOutOfRange() {
        assertThrows(IllegalArgumentException::class.java) { VerseId(0, 1, 1) }
        assertThrows(IllegalArgumentException::class.java) { VerseId(1, 0, 1) }
        assertThrows(IllegalArgumentException::class.java) { VerseId(1, 1, 0) }
    }

    @Test
    fun ordersByBookThenChapterThenVerseAsNumbers() {
        assertTrue(VerseId(2, 1, 1) > VerseId(1, 50, 26))
        assertTrue(VerseId(1, 10, 1) > VerseId(1, 9, 30))
        assertTrue(VerseId(1, 1, 10) > VerseId(1, 1, 9))
    }

    @Test
    fun splitsTheTestamentsAtMatthew() {
        assertEquals(Testament.OLD, testamentOf(1))
        assertEquals(Testament.OLD, testamentOf(39))
        assertEquals(Testament.NEW, testamentOf(40))
        assertEquals(Testament.NEW, testamentOf(66))
        assertEquals(listOf("old", "new"), Testament.entries.map { it.code })
        assertThrows(IllegalArgumentException::class.java) { testamentOf(67) }
    }
}
