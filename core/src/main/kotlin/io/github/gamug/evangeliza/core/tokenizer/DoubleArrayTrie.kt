package io.github.gamug.evangeliza.core.tokenizer

private const val BYTE_MASK = 0xFF
private const val LEAF_FLAG_SHIFT = 8
private const val VALUE_MASK = 0x7FFFFFFF
private const val LABEL_MASK = Int.MIN_VALUE or BYTE_MASK
private const val OFFSET_SHIFT = 10
private const val EXTENSION_BIT = 1 shl 9
private const val EXTENSION_SHIFT_DOWN = 6

/** Returned by [DoubleArrayTrie.firstPrefixValue] when no key is a prefix of the input. */
internal const val NO_MATCH = -1

/**
 * A read-only darts-clone double-array trie, the format of the sentencepiece precompiled charsmap.
 * The units are unsigned 32-bit values held in an Int array, so every test on a unit uses bit operations.
 */
internal class DoubleArrayTrie(private val units: IntArray) {
    init {
        require(units.isNotEmpty()) { "a double-array trie needs at least the root unit" }
    }

    /**
     * Returns the value of the shortest key that is a prefix of [key], or [NO_MATCH]. The search stops
     * at the first 0x00 byte of [key], as the common-prefix search of darts-clone does.
     */
    fun firstPrefixValue(key: ByteArray): Int {
        var pos = offset(units[0])
        for (byte in key) {
            val c = byte.toInt() and BYTE_MASK
            val unit = if (c == 0) null else units.getOrNull(pos xor c)
            if (unit == null || label(unit) != c) break
            pos = pos xor c xor offset(unit)
            if (hasLeaf(unit)) return leafValue(pos)
        }
        return NO_MATCH
    }

    private fun leafValue(pos: Int): Int = if (pos in
        units.indices
    ) {
        units[pos] and VALUE_MASK
    } else {
        NO_MATCH
    }

    private fun hasLeaf(unit: Int): Boolean = ((unit ushr LEAF_FLAG_SHIFT) and 1) == 1

    private fun label(unit: Int): Int = unit and LABEL_MASK

    private fun offset(unit: Int): Int =
        (unit ushr OFFSET_SHIFT) shl ((unit and EXTENSION_BIT) ushr EXTENSION_SHIFT_DOWN)
}
