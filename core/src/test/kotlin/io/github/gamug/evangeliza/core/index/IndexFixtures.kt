package io.github.gamug.evangeliza.core.index

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.search.Int8Quantizer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Random

/** Invented data only: no Bible text and no real model output. */
internal object IndexFixtures {
    const val DIMENSION = 4
    const val BIBLE_VERSION = "rvg_2004"

    val identity: IndexIdentity = PinnedIndexIdentity.V1
    val expectation = IndexExpectation(identity, DIMENSION, BIBLE_VERSION)
    val verseIds = listOf(VerseId(1, 1, 1), VerseId(1, 1, 2), VerseId(43, 3, 16))

    fun content(
        dimension: Int = DIMENSION,
        ids: List<VerseId> = verseIds,
        seed: Long = 7
    ): IndexContent {
        val random = Random(seed)
        val rows =
            ids.map { id ->
                val floats = FloatArray(dimension) { random.nextFloat() * 2f - 1f }
                IndexRow(id, Int8Quantizer.quantize(floats))
            }
        return IndexContent(identity, BIBLE_VERSION, dimension, rows)
    }

    fun bytes(): ByteArray = IndexWriter.encode(content())

    fun mutate(source: ByteArray, edit: ByteBuffer.() -> Unit): ByteArray {
        val copy = source.copyOf()
        ByteBuffer.wrap(copy).order(ByteOrder.LITTLE_ENDIAN).edit()
        return copy
    }
}
