package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.index.HEADER_SIZE
import io.github.gamug.evangeliza.core.index.IndexReader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IndexToleranceTest {
    private val reference = buildExcerpt(FakeTokenizer(), FakeEncoderSession())

    private fun edited(edit: ByteBuffer.(vectors: Int, scales: Int) -> Unit): ByteArray {
        val copy = reference.copyOf()
        val body = ByteBuffer.wrap(copy).order(ByteOrder.LITTLE_ENDIAN)
        val layout = IndexReader.readHeader(ByteBuffer.wrap(reference)).layout
        body.edit(layout.vectorsOffset.toInt(), layout.scalesOffset.toInt())
        return copy
    }

    @Test
    fun theSameBytesAreWithinTolerance() {
        assertTrue(IndexTolerance.within(reference, reference.copyOf()))
    }

    @Test
    fun anInt8ValueOffByOneIsWithinTolerance() {
        val other = edited { vectors, _ -> put(vectors, (get(vectors) + 1).toByte()) }
        assertTrue(IndexTolerance.within(reference, other))
    }

    @Test
    fun anInt8ValueOffByTwoIsNot() {
        val other = edited { vectors, _ -> put(vectors, (get(vectors) + 2).toByte()) }
        assertFalse(IndexTolerance.within(reference, other))
    }

    @Test
    fun aScaleWithinOneThousandthIsWithinTolerance() {
        val other = edited { _, scales -> putFloat(scales, getFloat(scales) * 1.0005f) }
        assertTrue(IndexTolerance.within(reference, other))
    }

    @Test
    fun aScaleOffByOnePercentIsNot() {
        val other = edited { _, scales -> putFloat(scales, getFloat(scales) * 1.01f) }
        assertFalse(IndexTolerance.within(reference, other))
    }

    @Test
    fun aDifferentVerseIdIsNot() {
        val other = edited { _, _ -> putInt(HEADER_SIZE, 0) }
        assertFalse(IndexTolerance.within(reference, other))
    }

    @Test
    fun aDifferentSizeIsNot() {
        assertFalse(IndexTolerance.within(reference, reference.copyOf(reference.size + 1)))
    }
}
