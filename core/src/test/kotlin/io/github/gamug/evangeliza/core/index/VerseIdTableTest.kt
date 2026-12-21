package io.github.gamug.evangeliza.core.index

import io.github.gamug.evangeliza.core.bible.VerseId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class VerseIdTableTest {
    @Test
    fun packsAndUnpacks() {
        assertEquals(43003016, VerseIdTable.pack(VerseId(43, 3, 16)))
        assertEquals(VerseId(43, 3, 16), VerseIdTable.unpack(43003016))
        assertEquals(66999999, VerseIdTable.pack(VerseId(66, 999, 999)))
        assertEquals(VerseId(1, 1, 1), VerseIdTable.unpack(1001001))
    }

    @Test
    fun packRejectsPartsAbove999() {
        assertThrows(IllegalArgumentException::class.java) {
            VerseIdTable.pack(VerseId(1, 1000, 1))
        }
        assertThrows(IllegalArgumentException::class.java) {
            VerseIdTable.pack(VerseId(1, 1, 1000))
        }
    }

    @Test
    fun unpackRejectsInvalidValues() {
        for (value in listOf(
            0,
            -1,
            1001,
            67001001,
            1000001,
            1001000,
            Int.MIN_VALUE,
            Int.MAX_VALUE
        )) {
            assertNull("value $value", VerseIdTable.unpack(value))
        }
    }

    @Test
    fun canonicalNeedsStrictlyIncreasingValidIds() {
        assertTrue(VerseIdTable.isCanonical(intArrayOf(1001001, 1001002, 2001001)))
        assertFalse(VerseIdTable.isCanonical(intArrayOf(1001002, 1001001)))
        assertFalse(VerseIdTable.isCanonical(intArrayOf(1001001, 1001001)))
        assertFalse(VerseIdTable.isCanonical(intArrayOf(1001001, 0)))
    }
}
