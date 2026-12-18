package io.github.gamug.evangeliza.core.search

import java.nio.ByteBuffer

/**
 * Int8 vectors read from a [ByteBuffer], such as a memory-mapped file. The view starts at the buffer's
 * position and [ByteBuffer.remaining] must equal count x dimension. Thread-safe: no mutable field.
 */
class BufferInt8Vectors(
    buffer: ByteBuffer,
    private val scales: FloatArray,
    override val dimension: Int
) : Int8Vectors {
    override val count: Int = scales.size
    private val slice: ByteBuffer = buffer.slice()

    init {
        checkScales(scales, dimension)
        require(slice.remaining().toLong() == count.toLong() * dimension) {
            "buffer has ${slice.remaining()} bytes, expected $count x $dimension"
        }
    }

    override fun scale(index: Int): Float = scales[index]

    override fun dotAll(query: ByteArray, out: IntArray) {
        checkDotArguments(this, query, out)
        val view = slice.duplicate()
        val scratch = ByteArray(dimension)
        for (i in 0 until count) {
            view.get(scratch)
            out[i] = dot(scratch, 0, query)
        }
    }
}
