package io.github.gamug.evangeliza.testing

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.index.IndexContent
import io.github.gamug.evangeliza.core.index.IndexExpectation
import io.github.gamug.evangeliza.core.index.IndexIdentity
import io.github.gamug.evangeliza.core.index.IndexReader
import io.github.gamug.evangeliza.core.index.IndexRow
import io.github.gamug.evangeliza.core.index.IndexWriter
import io.github.gamug.evangeliza.core.index.LoadedIndex
import io.github.gamug.evangeliza.core.index.PinnedIndexIdentity
import io.github.gamug.evangeliza.core.search.Int8Quantizer
import java.nio.ByteBuffer

/** Test helper: tiny indexes of invented verse ids. Row i holds the unit vector of axis i. */
object TestIndexes {
    const val DIMENSION = PinnedIndexIdentity.DIMENSION
    const val BUNDLED = "rvg_2004"

    val verseIds = listOf(VerseId(1, 1, 1), VerseId(1, 1, 2), VerseId(43, 3, 16))

    /** The unit vector of [axis]. */
    fun axis(axis: Int): FloatArray = FloatArray(DIMENSION) { if (it == axis) 1f else 0f }

    fun bytes(
        bibleVersion: String = BUNDLED,
        identity: IndexIdentity = PinnedIndexIdentity.V1
    ): ByteArray {
        val rows = verseIds.mapIndexed { i, id -> IndexRow(id, Int8Quantizer.quantize(axis(i))) }
        return IndexWriter.encode(IndexContent(identity, bibleVersion, DIMENSION, rows))
    }

    fun expectation(bibleVersion: String = BUNDLED) =
        IndexExpectation(PinnedIndexIdentity.V1, DIMENSION, bibleVersion)

    fun loaded(): LoadedIndex =
        IndexReader.read(ByteBuffer.wrap(bytes()), expectation(), verifyPayload = true)
}
