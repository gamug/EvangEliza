package io.github.gamug.evangeliza.core.tokenizer

import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test

class DoubleArrayTrieTest {
    private fun search(trie: DoubleArrayTrie, key: String) =
        trie.firstPrefixValue(key.toByteArray(Charsets.UTF_8))

    @Test
    fun findsAnExactKey() {
        val trie = DoubleArrayTrie(DoubleArrayBuilder.units(mapOf("abc" to 7, "xyz" to 9)))
        assertEquals(7, search(trie, "abc"))
        assertEquals(9, search(trie, "xyz"))
    }

    @Test
    fun returnsTheShortestMatchingPrefixFirst() {
        val trie = DoubleArrayTrie(DoubleArrayBuilder.units(mapOf("a" to 1, "ab" to 2, "abc" to 3)))
        assertEquals(1, search(trie, "abcd"))
        assertEquals(1, search(trie, "a"))
        assertEquals(
            2,
            search(DoubleArrayTrie(DoubleArrayBuilder.units(mapOf("ab" to 2, "abc" to 3))), "abcd")
        )
    }

    @Test
    fun returnsNoMatchWhenNoKeyIsAPrefix() {
        val trie = DoubleArrayTrie(DoubleArrayBuilder.units(mapOf("abc" to 3)))
        assertEquals(NO_MATCH, search(trie, "ab"))
        assertEquals(NO_MATCH, search(trie, "zzz"))
        assertEquals(NO_MATCH, search(trie, ""))
    }

    @Test
    fun aLabelMismatchStopsTheSearch() {
        val trie = DoubleArrayTrie(DoubleArrayBuilder.units(mapOf("ab" to 1, "ac" to 2, "b" to 3)))
        assertEquals(NO_MATCH, search(trie, "ad"))
        assertEquals(3, search(trie, "b"))
    }

    @Test
    fun aZeroByteStopsTheKey() {
        val trie = DoubleArrayTrie(DoubleArrayBuilder.units(mapOf("a" to 1, "ab" to 2)))
        assertEquals(1, trie.firstPrefixValue(byteArrayOf('a'.code.toByte(), 0, 'b'.code.toByte())))
        assertEquals(NO_MATCH, trie.firstPrefixValue(byteArrayOf(0, 'a'.code.toByte())))
    }

    @Test
    fun multiByteKeysWork() {
        val trie = DoubleArrayTrie(DoubleArrayBuilder.units(mapOf("\u00E9" to 5, "\uFB01" to 6)))
        assertEquals(5, search(trie, "\u00E9x"))
        assertEquals(6, search(trie, "\uFB01"))
    }

    @Test
    fun aPositionOutsideTheUnitsIsNoMatch() {
        // One root unit whose offset sends every first byte far outside the array.
        val trie = DoubleArrayTrie(intArrayOf(1 shl 20 shl 10))
        assertEquals(NO_MATCH, search(trie, "a"))
        // A leaf flag whose leaf position is outside the array.
        val units = intArrayOf(96 shl 10, 'a'.code or (1 shl 8) or (500 shl 10))
        assertEquals(NO_MATCH, search(DoubleArrayTrie(units), "a"))
    }

    @Test
    fun anExtendedOffsetIsShifted() {
        // Extension bit 9: the stored 3 means 3 shl 8 = 768, so the root points at index 768.
        val units = IntArray(1000)
        units[0] = (3 shl 10) or (1 shl 9)
        units[768 xor 'a'.code] = 'a'.code or (1 shl 8) or (1 shl 10)
        units[(768 xor 'a'.code) xor 1] = 42 or Int.MIN_VALUE
        assertEquals(42, search(DoubleArrayTrie(units), "a"))
    }

    @Test
    fun anEmptyUnitArrayIsRejected() {
        try {
            DoubleArrayTrie(IntArray(0))
            fail("expected an IllegalArgumentException")
        } catch (expected: IllegalArgumentException) {
            assertEquals("a double-array trie needs at least the root unit", expected.message)
        }
    }
}
