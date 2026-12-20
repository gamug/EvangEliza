package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.embedding.PinnedEncoder
import io.github.gamug.evangeliza.core.embedding.SequenceEmbedder
import io.github.gamug.evangeliza.core.index.IndexExpectation
import io.github.gamug.evangeliza.core.index.IndexReader
import io.github.gamug.evangeliza.core.index.PinnedIndexIdentity
import java.nio.ByteBuffer
import org.junit.Assert.assertEquals
import org.junit.Test

class VariantSemanticRetrieverTest {
    private val rows = Excerpt.rows()
    private val queries = listOf("agua viva", "  el río  ", "luz clara", "pan y música")

    private fun embedder() = SequenceEmbedder(FakeEncoderSession())

    private fun embedRaw(): EmbeddedPassages {
        val tokenizer = FakeTokenizer()
        val embedder = embedder()
        val values = FloatArray(rows.size * PinnedEncoder.DIMENSION)
        VariantTexts.passageInputs(PassageFormat.RAW, rows).forEachIndexed { row, input ->
            embedder.embed(tokenizer.encode(input))
                .copyInto(values, row * PinnedEncoder.DIMENSION)
        }
        return EmbeddedPassages(rows.size, PinnedEncoder.DIMENSION, values)
    }

    private fun variantRetriever(scoring: VectorScoring): SemanticRetriever {
        val tokenizer = FakeTokenizer()
        val embedder = embedder()
        return VariantSemanticRetriever(
            rows.map { it.verseId },
            rowSearch(scoring, embedRaw())
        ) { query ->
            embedder.embed(
                tokenizer.encode(VariantTexts.queryInput(QueryFormat.QUERY_PREFIX, query))
            )
        }
    }

    private fun productionRetriever(): SemanticRetriever {
        val bytes = buildExcerpt(FakeTokenizer(), FakeEncoderSession())
        val expected = IndexExpectation(PinnedIndexIdentity.V1, PinnedEncoder.DIMENSION, "rvg_2004")
        val index = IndexReader.read(ByteBuffer.wrap(bytes), expected, verifyPayload = true)
        return IndexSemanticRetriever(index, FakeTokenizer()::encode, embedder())
    }

    @Test
    fun int8RowSearchGivesTheSameListsAsTheProductionPath() {
        val production = productionRetriever()
        val variant = variantRetriever(VectorScoring.INT8)
        for (query in queries) {
            for (n in listOf(1, 3, Excerpt.ROWS, 20)) {
                assertEquals("$query $n", production.top(query, n), variant.top(query, n))
            }
        }
    }

    @Test
    fun floatRowSearchMapsRowsToVerseIds() {
        val found = variantRetriever(VectorScoring.FLOAT).top("agua viva", 3)
        assertEquals(3, found.size)
        assertEquals(3, found.toSet().size)
        assertEquals(true, rows.map { it.verseId }.containsAll(found))
    }

    @Test
    fun aPassageEmbeddedAsTheQueryComesFirstWithFloatScoring() {
        val passages = embedRaw()
        val search = rowSearch(VectorScoring.FLOAT, passages)
        for (row in rows.indices) {
            assertEquals(row, search(passages.row(row), 1).single())
        }
    }
}
