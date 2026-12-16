package io.github.gamug.evangeliza.core.tokenizer.parity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

private fun lines(vararg bytes: Int): List<String> =
    readQueryLines(ByteArray(bytes.size) { bytes[it].toByte() }, "q.txt")

private fun message(bytes: ByteArray): String = assertThrows(ParityInputException::class.java) {
    readQueryLines(bytes, "q.txt")
}.message.orEmpty()

class QueryLinesTest {
    @Test
    fun splitsLinesWithAndWithoutAFinalLineFeed() {
        assertEquals(listOf("uno", "dos"), readQueryLines("uno\ndos\n".toByteArray(), "q.txt"))
        assertEquals(listOf("uno", "dos"), readQueryLines("uno\ndos".toByteArray(), "q.txt"))
    }

    @Test
    fun anEmptyFileHasNoLines() {
        assertEquals(emptyList<String>(), lines())
    }

    @Test
    fun keepsAccentsAndTheEnye() {
        assertEquals(
            listOf("¿Quién? ñandú"),
            readQueryLines("¿Quién? ñandú\n".toByteArray(), "q.txt")
        )
    }

    @Test
    fun rejectsAByteOrderMark() {
        assertEquals(
            "FAILED: the input starts with a byte order mark [q.txt]",
            message(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte(), 0x61))
        )
    }

    @Test
    fun rejectsACarriageReturn() {
        assertEquals(
            "FAILED: the input contains a carriage return; use LF line endings [q.txt]",
            message("a\r\nb\n".toByteArray())
        )
    }

    @Test
    fun rejectsInvalidUtf8() {
        val text = message(byteArrayOf(0x61, 0xC3.toByte(), 0x28, 0x0A))
        assertEquals(true, text.startsWith("FAILED: the input is not valid UTF-8: "))
    }

    @Test
    fun anEmptyLineNamesItsNumber() {
        assertEquals(
            "FAILED: line 2 of the input is empty [q.txt]",
            message("uno\n\ntres\n".toByteArray())
        )
    }

    @Test
    fun aFileOfOnlyALineFeedHasAnEmptyFirstLine() {
        assertEquals("FAILED: line 1 of the input is empty [q.txt]", message("\n".toByteArray()))
    }
}
