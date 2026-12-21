package io.github.gamug.evangeliza.core.bible

import java.io.ByteArrayInputStream
import org.junit.Assert.assertEquals
import org.junit.Test

class Utf8LineReaderTest {
    @Test
    fun bulkReadsStopAtTheEndOfEachLine() {
        val reader = reader("ab\ncdé\n")
        val buffer = CharArray(10)

        assertEquals(3, reader.read(buffer, 0, buffer.size))
        assertEquals("ab\n", String(buffer, 0, 3))
        assertEquals(2, reader.read(buffer, 1, 2))
        assertEquals("cd", String(buffer, 1, 2))
        assertEquals(0, reader.read(buffer, 0, 0))
        assertEquals(2, reader.read(buffer, 0, buffer.size))
        assertEquals("é\n", String(buffer, 0, 2))
        assertEquals(-1, reader.read(buffer, 0, buffer.size))
    }

    @Test
    fun anInputThatIsOnlyAByteOrderMarkIsEmpty() {
        assertEquals(-1, reader("\uFEFF").read())
    }

    private fun reader(text: String) = Utf8LineReader(ByteArrayInputStream(text.toByteArray()))
}
