package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.embedding.PinnedEncoder
import io.github.gamug.evangeliza.core.embedding.SequenceEmbedder
import io.github.gamug.evangeliza.core.index.IndexExpectation
import io.github.gamug.evangeliza.core.index.IndexReader
import io.github.gamug.evangeliza.core.index.PinnedIndexIdentity
import io.github.gamug.evangeliza.core.search.Int8Quantizer
import io.github.gamug.evangeliza.core.tokenizer.passageInput
import java.nio.ByteBuffer
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PassageIndexBuilderTest {
    private val identity = PinnedIndexIdentity.V1
    private val tokenizer = FakeTokenizer()
    private val session = FakeEncoderSession()
    private val builder = PassageIndexBuilder(tokenizer, SequenceEmbedder(session), identity)

    @Test
    fun embedsEveryRowWithThePassagePrefixAndRawText() {
        val rows = Excerpt.rows()
        builder.build("rvg_2004", rows.asSequence())
        assertEquals(rows.map { passageInput(it.text) }, tokenizer.seen)
        assertEquals(Excerpt.ROWS, session.runs)
    }

    @Test
    fun theFileReadsBackWithTheRowsInOrder() {
        val rows = Excerpt.rows()
        val bytes = builder.build("rvg_2004", rows.asSequence())
        val expected = IndexExpectation(identity, PinnedEncoder.DIMENSION, "rvg_2004")
        val loaded = IndexReader.read(ByteBuffer.wrap(bytes), expected, verifyPayload = true)
        assertEquals(rows.map { it.verseId }, List(loaded.count) { loaded.verseIdOf(it) })
    }

    @Test
    fun storedVectorsAreTheQuantizedEmbeddings() {
        val rows = Excerpt.rows()
        val bytes = builder.build("rvg_2004", rows.asSequence())
        val expected = IndexExpectation(identity, PinnedEncoder.DIMENSION, "rvg_2004")
        val loaded = IndexReader.read(ByteBuffer.wrap(bytes), expected, verifyPayload = false)
        val direct = SequenceEmbedder(FakeEncoderSession())
        val first = Int8Quantizer.quantize(
            direct.embed(FakeTokenizer().encode(passageInput(rows[0].text)))
        )
        assertEquals(first.scale, loaded.vectors.scale(0), 0f)
        val out = IntArray(loaded.count)
        loaded.vectors.dotAll(first.values, out)
        assertEquals(first.values.sumOf { it * it }, out[0])
    }

    @Test
    fun theSameRowsGiveTheSameBytes() {
        val rows = Excerpt.rows()
        val first = builder.build("rv_1909", rows.asSequence())
        val second = builder.build("rv_1909", rows.asSequence())
        assertArrayEquals(first, second)
    }

    @Test
    fun progressCountsRowsDone() {
        val seen = ArrayList<Int>()
        builder.build("rvg_2004", Excerpt.rows().asSequence()) { seen += it }
        assertEquals((1..Excerpt.ROWS).toList(), seen)
    }

    @Test
    fun noRowsIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            builder.build("rvg_2004", emptySequence())
        }
    }
}
