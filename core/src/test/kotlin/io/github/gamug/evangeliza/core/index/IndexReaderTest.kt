package io.github.gamug.evangeliza.core.index

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.search.HeapInt8Vectors
import io.github.gamug.evangeliza.core.search.Int8Vectors
import io.github.gamug.evangeliza.core.search.SearchHit
import java.io.File
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.StandardOpenOption
import java.util.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class IndexReaderTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val dimension = 16
    private val ids = (1..40).map { VerseId(1 + it / 20, 1 + it / 5, 1 + it % 5) }
    private val content = IndexFixtures.content(dimension, ids, seed = 11)
    private val bytes = IndexWriter.encode(content)
    private val expected =
        IndexExpectation(IndexFixtures.identity, dimension, IndexFixtures.BIBLE_VERSION)
    private val query = ByteArray(dimension).also { Random(3).nextBytes(it) }

    private fun dots(vectors: Int8Vectors) = IntArray(vectors.count).also {
        vectors.dotAll(query, it)
    }

    private fun assertMatchesContent(index: LoadedIndex) {
        val data = ByteArray(ids.size * dimension)
        content.rows.forEachIndexed { i, row -> row.vector.values.copyInto(data, i * dimension) }
        val heap =
            HeapInt8Vectors(data, FloatArray(ids.size) { content.rows[it].vector.scale }, dimension)
        assertEquals(ids.size, index.count)
        assertArrayEquals(dots(heap), dots(index.vectors))
        for (i in ids.indices) {
            assertEquals(heap.scale(i), index.vectors.scale(i), 0f)
            assertEquals(ids[i], index.verseIdOf(i))
        }
        assertEquals(ids[7], index.verseIdOf(SearchHit(7, 0.5f)))
        assertEquals(IndexFixtures.BIBLE_VERSION, index.header.bibleVersion)
    }

    @Test
    fun readsFromAHeapBuffer() {
        assertMatchesContent(
            IndexReader.read(ByteBuffer.wrap(bytes), expected, verifyPayload = true)
        )
    }

    @Test
    fun readsFromADirectBuffer() {
        val direct = ByteBuffer.allocateDirect(bytes.size).put(bytes)
        direct.flip()
        assertMatchesContent(IndexReader.read(direct, expected, verifyPayload = true))
    }

    @Test
    fun readsFromANonZeroPositionAndLeavesItAlone() {
        val padded = ByteBuffer.allocate(bytes.size + 100)
        padded.position(37)
        padded.put(bytes)
        padded.position(37)
        padded.limit(37 + bytes.size)
        val limit = padded.limit()
        assertMatchesContent(IndexReader.read(padded, expected, verifyPayload = true))
        IndexReader.readHeader(padded)
        assertEquals(37, padded.position())
        assertEquals(limit, padded.limit())
    }

    @Test
    fun readsFromAMappedFileAndTheViewIsReadOnly() {
        val file: File = folder.newFile("index.vec").also { it.writeBytes(bytes) }
        FileChannel.open(file.toPath(), StandardOpenOption.READ).use { channel ->
            val mapped = channel.map(FileChannel.MapMode.READ_ONLY, 0, channel.size())
            val index = IndexReader.read(mapped, expected, verifyPayload = true)
            assertMatchesContent(index)
            assertEquals(0, mapped.position())
        }
    }

    @Test
    fun payloadIsOnlyHashedWhenAsked() {
        val damaged = IndexFixtures.mutate(bytes) {
            put(bytes.size - 1, (get(bytes.size - 1) + 1).toByte())
        }
        IndexReader.read(ByteBuffer.wrap(damaged), expected, verifyPayload = false)
        val error =
            assertThrows(IndexRejectedException::class.java) {
                IndexReader.read(ByteBuffer.wrap(damaged), expected, verifyPayload = true)
            }
        assertEquals(IndexRejection.PAYLOAD_HASH_MISMATCH, error.reason)
    }

    @Test
    fun aLaterMinorVersionAndNonZeroReservedBytesAreAccepted() {
        val later =
            IndexFixtures.mutate(bytes) {
                putShort(10, 7)
                put(36, 1)
                put(400, 9)
            }
        val index = IndexReader.read(ByteBuffer.wrap(later), expected, verifyPayload = true)
        assertEquals(7, index.header.formatMinor)
        assertMatchesContent(index)
    }

    @Test
    fun readHeaderReturnsTheIdentity() {
        val header = IndexReader.readHeader(ByteBuffer.wrap(bytes))
        assertEquals(IndexFixtures.identity, header.identity)
        assertEquals(40, header.count)
        assertEquals(dimension, header.dimension)
        assertEquals(IndexLayout.of(40, dimension).fileSize, bytes.size.toLong())
        assertFalse(header.payloadSha256.isEmpty())
        assertTrue(header.formatMinor == 0)
    }
}
