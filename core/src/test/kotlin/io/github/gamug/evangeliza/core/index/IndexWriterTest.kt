package io.github.gamug.evangeliza.core.index

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.hash.Sha256
import io.github.gamug.evangeliza.core.search.QuantizedVector
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class IndexWriterTest {
    private val bytes = IndexFixtures.bytes()
    private val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)

    private fun hexOf(from: Int, to: Int) = Sha256.hex(bytes.copyOfRange(from, to))

    private fun text(at: Int, size: Int): String {
        val field = bytes.copyOfRange(at, at + size)
        val end = field.indexOf(0).let { if (it < 0) size else it }
        return String(field, 0, end, Charsets.UTF_8)
    }

    @Test
    fun goldenFixedFields() {
        assertEquals(16396, bytes.size)
        assertEquals("45565a4944580d0a", hexOf(0, 8))
        assertEquals("0100", hexOf(8, 10))
        assertEquals("0000", hexOf(10, 12))
        assertEquals("00100000", hexOf(12, 16))
        assertEquals("00000000", hexOf(16, 20))
        assertEquals("04000000", hexOf(20, 24))
        assertEquals("03000000", hexOf(24, 28))
        assertEquals("0100", hexOf(28, 30))
        assertEquals("0100", hexOf(30, 32))
        assertEquals("0000", hexOf(32, 34))
        assertEquals("0100", hexOf(34, 36))
        assertEquals("00000000", hexOf(36, 40))
        assertEquals("0010000000000000", hexOf(40, 48))
        assertEquals("0c10000000000000", hexOf(48, 56))
        assertEquals("0040000000000000", hexOf(56, 64))
        assertEquals("0c40000000000000", hexOf(64, 72))
    }

    @Test
    fun goldenIdentityFields() {
        assertEquals(PinnedIndexIdentity.MODEL_SHA256, hexOf(104, 136))
        assertEquals(PinnedIndexIdentity.MODEL_ID, text(136, 128))
        assertEquals("rvg_2004", text(264, 32))
        assertEquals("passage: ", text(296, 32))
        assertEquals("query: ", text(328, 32))
    }

    @Test
    fun goldenBlocks() {
        assertEquals(1001001, buf.getInt(4096))
        assertEquals(1001002, buf.getInt(4100))
        assertEquals(43003016, buf.getInt(4104))
        val first = IndexFixtures.content().rows[0].vector
        assertEquals(first.scale, buf.getFloat(4108), 0f)
        assertArrayEquals(first.values, bytes.copyOfRange(16384, 16388))
    }

    @Test
    fun payloadHashCoversEverythingAfterTheHeader() {
        assertEquals(Sha256.hex(Sha256.digest(bytes.copyOfRange(4096, bytes.size))), hexOf(72, 104))
    }

    @Test
    fun reservedBytesAndPaddingAreZero() {
        val reserved = listOf(36 until 40, 360 until 4096, 4120 until 16384)
        for (range in reserved) {
            assertEquals("range $range", true, range.all { bytes[it] == 0.toByte() })
        }
    }

    @Test
    fun theOutputIsDeterministic() {
        assertArrayEquals(bytes, IndexFixtures.bytes())
    }

    @Test
    fun badContentIsRefused() {
        val ok = IndexFixtures.content()
        val vector = QuantizedVector(ByteArray(IndexFixtures.DIMENSION), 1f)
        val unordered =
            listOf(IndexRow(VerseId(2, 1, 1), vector), IndexRow(VerseId(1, 1, 1), vector))
        val negative = listOf(IndexRow(VerseId(1, 1, 1), QuantizedVector(ByteArray(4), -1f)))
        val args =
            listOf(
                IndexContent(ok.identity, ok.bibleVersion, ok.dimension, emptyList()),
                IndexContent(ok.identity, ok.bibleVersion, ok.dimension, unordered),
                IndexContent(ok.identity, ok.bibleVersion, ok.dimension + 1, ok.rows),
                IndexContent(ok.identity, ok.bibleVersion, ok.dimension, negative),
                IndexContent(ok.identity, "x".repeat(33), ok.dimension, ok.rows)
            )
        for (content in args) {
            assertThrows(IllegalArgumentException::class.java) { IndexWriter.encode(content) }
        }
    }
}
