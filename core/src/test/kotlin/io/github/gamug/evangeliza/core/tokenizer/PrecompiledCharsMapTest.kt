package io.github.gamug.evangeliza.core.tokenizer

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class PrecompiledCharsMapTest {
    private val rules = linkedMapOf(
        "\uFB01" to "fi",
        "e\u0301" to "\u00E9",
        "\u200B" to "",
        "a" to "A"
    )
    private val map = PrecompiledCharsMap.fromBase64(DoubleArrayBuilder.charsMapBase64(rules))

    private fun assertMalformed(bytes: ByteArray, expected: String) {
        try {
            PrecompiledCharsMap.fromBase64(Base64.getEncoder().encodeToString(bytes))
            fail("expected a TokenizerFormatException")
        } catch (e: TokenizerFormatException) {
            assertTrue(e.message.orEmpty(), e.message.orEmpty().contains(expected))
        }
    }

    @Test
    fun replacesALigature() {
        assertEquals("fi", map.transform("\uFB01"))
    }

    @Test
    fun replacesABaseAndMark() {
        assertEquals("\u00E9", map.transform("e\u0301"))
    }

    @Test
    fun anEmptyReplacementDeletesTheText() {
        assertEquals("", map.transform("\u200B"))
    }

    @Test
    fun aPrefixKeyMatchesALongerText() {
        assertEquals("A", map.transform("a\u0301"))
    }

    @Test
    fun noRuleGivesNull() {
        assertNull(map.transform("z"))
        assertNull(map.transform("e"))
    }

    @Test
    fun rejectsInvalidBase64() {
        try {
            PrecompiledCharsMap.fromBase64("***")
            fail("expected a TokenizerFormatException")
        } catch (e: TokenizerFormatException) {
            assertTrue(e.message.orEmpty().contains("base64"))
        }
    }

    @Test
    fun rejectsFewerThanFourBytes() {
        assertMalformed(byteArrayOf(1, 0, 0), "fewer than 4")
    }

    @Test
    fun rejectsATrieSizeThatIsNotAMultipleOfFour() {
        val bytes = ByteBuffer.allocate(10).order(ByteOrder.LITTLE_ENDIAN).putInt(6).array()
        assertMalformed(bytes, "trie size 6")
    }

    @Test
    fun rejectsATrieSizeLargerThanTheData() {
        val bytes = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putInt(16).array()
        assertMalformed(bytes, "trie size 16")
    }

    @Test
    fun rejectsAnEmptyTrie() {
        assertMalformed(
            ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putInt(0).array(),
            "trie size 0"
        )
    }

    @Test
    fun rejectsReplacementDataThatIsNotUtf8() {
        val good = DoubleArrayBuilder.charsMapBlob(mapOf("a" to "b"))
        assertMalformed(good + byteArrayOf(0xC3.toByte()), "not valid UTF-8")
    }

    @Test
    fun rejectsAValueOutsideTheReplacementData() {
        val units = DoubleArrayBuilder.units(mapOf("a" to 50))
        val bytes = ByteBuffer.allocate(4 + units.size * 4 + 2).order(ByteOrder.LITTLE_ENDIAN)
        bytes.putInt(units.size * 4)
        units.forEach { bytes.putInt(it) }
        val charsMap = PrecompiledCharsMap.fromBase64(
            Base64.getEncoder().encodeToString(bytes.array())
        )
        try {
            charsMap.transform("a")
            fail("expected a TokenizerFormatException")
        } catch (e: TokenizerFormatException) {
            assertTrue(e.message.orEmpty().contains("points to byte 50"))
        }
    }
}
