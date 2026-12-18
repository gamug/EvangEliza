package io.github.gamug.evangeliza.core.search

import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.StandardOpenOption
import java.util.Random
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class Int8VectorsTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val dimension = 16
    private val count = 7
    private val data = ByteArray(count * dimension).also { Random(5).nextBytes(it) }
    private val scales = FloatArray(count) { 0.01f * (it + 1) }
    private val query = ByteArray(dimension).also { Random(6).nextBytes(it) }

    private fun naive(): IntArray =
        IntArray(count) { v -> (0 until dimension).sumOf { data[v * dimension + it] * query[it] } }

    private fun dots(vectors: Int8Vectors): IntArray = IntArray(vectors.count).also {
        vectors.dotAll(query, it)
    }

    @Test
    fun heapDotAllMatchesNaiveDot() {
        assertArrayEquals(naive(), dots(HeapInt8Vectors(data, scales, dimension)))
    }

    @Test
    fun bufferDotAllMatchesHeapForWrappedSliceWithOffset() {
        val padded = ByteBuffer.allocate(9 + data.size)
        padded.position(9)
        padded.put(data)
        padded.position(9)
        assertArrayEquals(naive(), dots(BufferInt8Vectors(padded, scales, dimension)))
        assertArrayEquals(naive(), dots(BufferInt8Vectors(padded, scales, dimension)))
    }

    @Test
    fun bufferDotAllMatchesHeapForDirectBuffer() {
        val direct = ByteBuffer.allocateDirect(data.size)
        direct.put(data)
        direct.flip()
        assertArrayEquals(naive(), dots(BufferInt8Vectors(direct, scales, dimension)))
    }

    @Test
    fun bufferDotAllMatchesHeapForMemoryMappedTempFile() {
        val file = folder.newFile("vectors.i8")
        file.writeBytes(data)
        FileChannel.open(file.toPath(), StandardOpenOption.READ).use { channel ->
            val mapped = channel.map(FileChannel.MapMode.READ_ONLY, 0, channel.size())
            assertArrayEquals(naive(), dots(BufferInt8Vectors(mapped, scales, dimension)))
        }
    }

    @Test
    fun rejectsSizeMismatchNonPositiveDimensionAndBadScales() {
        assertThrows(IllegalArgumentException::class.java) {
            HeapInt8Vectors(ByteArray(10), scales, dimension)
        }
        assertThrows(IllegalArgumentException::class.java) {
            BufferInt8Vectors(ByteBuffer.allocate(10), scales, dimension)
        }
        assertThrows(IllegalArgumentException::class.java) {
            HeapInt8Vectors(ByteArray(0), FloatArray(0), 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            HeapInt8Vectors(ByteArray(dimension), floatArrayOf(-1f), dimension)
        }
        assertThrows(IllegalArgumentException::class.java) {
            HeapInt8Vectors(ByteArray(dimension), floatArrayOf(Float.NaN), dimension)
        }
    }

    @Test
    fun rejectsQueryOrOutputOfWrongLength() {
        val vectors = HeapInt8Vectors(data, scales, dimension)
        assertThrows(IllegalArgumentException::class.java) {
            vectors.dotAll(ByteArray(3), IntArray(count))
        }
        assertThrows(IllegalArgumentException::class.java) { vectors.dotAll(query, IntArray(2)) }
    }
}
