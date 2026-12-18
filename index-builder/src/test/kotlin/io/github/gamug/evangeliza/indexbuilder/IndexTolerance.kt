package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.index.IndexReader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

/**
 * The tolerance of the real-model check (adr-019, RSK-004): floating-point kernels can differ between CPU types, so a
 * file from another machine may differ from the stored one. It is the same file when the headers apart from the
 * payload hash agree, the verse ids are equal, every int8 value differs by at most [MAX_INT8_DIFF] and every scale by
 * at most [MAX_SCALE_RELATIVE_DIFF] relative to the reference.
 */
internal object IndexTolerance {
    const val MAX_INT8_DIFF = 1
    const val MAX_SCALE_RELATIVE_DIFF = 1e-3f

    fun within(reference: ByteArray, actual: ByteArray): Boolean {
        val a = ByteBuffer.wrap(reference).order(ByteOrder.LITTLE_ENDIAN)
        val b = ByteBuffer.wrap(actual).order(ByteOrder.LITTLE_ENDIAN)
        val headerA = IndexReader.readHeader(a).copy(payloadSha256 = "")
        val headerB = IndexReader.readHeader(b).copy(payloadSha256 = "")
        if (headerA != headerB || reference.size != actual.size) return false
        val layout = headerA.layout
        return idsEqual(a, b, layout.verseIdsOffset.toInt(), layout.scalesOffset.toInt()) &&
            scalesClose(a, b, layout.scalesOffset.toInt(), headerA.count) &&
            vectorsClose(a, b, layout.vectorsOffset.toInt(), layout.fileSize.toInt())
    }

    private fun idsEqual(a: ByteBuffer, b: ByteBuffer, from: Int, to: Int): Boolean =
        (from until to).all { a.get(it) == b.get(it) }

    private fun scalesClose(a: ByteBuffer, b: ByteBuffer, from: Int, count: Int): Boolean =
        (0 until count).all {
            val x = a.getFloat(from + it * Float.SIZE_BYTES)
            val y = b.getFloat(from + it * Float.SIZE_BYTES)
            abs(x - y) <= MAX_SCALE_RELATIVE_DIFF * abs(x)
        }

    private fun vectorsClose(a: ByteBuffer, b: ByteBuffer, from: Int, to: Int): Boolean =
        (from until to).all { abs(a.get(it) - b.get(it)) <= MAX_INT8_DIFF }
}
