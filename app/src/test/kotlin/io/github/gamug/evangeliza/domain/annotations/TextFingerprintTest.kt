package io.github.gamug.evangeliza.domain.annotations

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TextFingerprintTest {
    @Test
    fun theHashIsTheLowercaseSha256OfTheWords() {
        val hash = TextFingerprint.of(mapOf(1 to "abc"), point(1, 0), point(1, 3))

        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", hash)
    }

    @Test
    fun aRunAcrossVersesJoinsThePiecesWithALineFeed() {
        val across = TextFingerprint.of(mapOf(1 to "xab", 2 to "cy"), point(1, 1), point(2, 1))
        val joined = TextFingerprint.of(mapOf(1 to "ab\nc"), point(1, 0), point(1, 4))

        assertEquals(joined, across)
    }

    @Test
    fun aMissingVerseABadOffsetOrAnEmptyRunHasNoFingerprint() {
        assertNull(TextFingerprint.of(TEXTS, point(1, 0), point(4, 1)))
        assertNull(TextFingerprint.of(TEXTS - 2, point(1, 0), point(3, 1)))
        assertNull(TextFingerprint.of(TEXTS, point(1, 0), point(1, len(1) + 1)))
        assertNull(TextFingerprint.of(TEXTS, point(1, len(1) + 1), point(2, 1)))
        assertNull(TextFingerprint.of(TEXTS, point(1, 3), point(1, 3)))
        assertNull(TextFingerprint.of(TEXTS, point(2, 0), point(1, 1)))
        assertNull(TextFingerprint.of(TEXTS, point(1, len(1)), point(2, 0)))
    }

    @Test
    fun aChangedTextChangesTheFingerprint() {
        val before = TextFingerprint.of(TEXTS, point(1, 0), point(1, 8))
        val after = TextFingerprint.of(mapOf(1 to "Palabrxs cambiadas"), point(1, 0), point(1, 8))

        assertNotNull(after)
        assertNotEquals(before, after)
    }
}
