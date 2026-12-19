package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.embedding.PinnedEncoder
import io.github.gamug.evangeliza.core.embedding.SequenceEmbedder
import io.github.gamug.evangeliza.core.index.IndexExpectation
import io.github.gamug.evangeliza.core.index.IndexReader
import io.github.gamug.evangeliza.core.index.LoadedIndex
import io.github.gamug.evangeliza.core.index.PinnedIndexIdentity
import io.github.gamug.evangeliza.core.tokenizer.passageInput
import java.nio.ByteBuffer
import org.junit.Assert.assertEquals
import org.junit.Test

class IndexSemanticRetrieverTest {
    private val rows = Excerpt.rows()
    private val tokenizer = FakeTokenizer()

    private fun loaded(): LoadedIndex {
        val bytes = buildExcerpt(FakeTokenizer(), FakeEncoderSession())
        val expected = IndexExpectation(PinnedIndexIdentity.V1, PinnedEncoder.DIMENSION, "rvg_2004")
        return IndexReader.read(ByteBuffer.wrap(bytes), expected, verifyPayload = true)
    }

    private fun retriever(tokenize: (String) -> IntArray = tokenizer::encode) =
        IndexSemanticRetriever(loaded(), tokenize, SequenceEmbedder(FakeEncoderSession()))

    @Test
    fun theQueryIsTrimmedAndPrefixedBeforeTokenizing() {
        retriever().top("  agua viva ", 3)
        assertEquals(listOf("query: agua viva"), tokenizer.seen)
    }

    @Test
    fun aQueryEmbeddedLikeAPassageFindsThatPassageFirst() {
        for (row in rows) {
            val found =
                retriever { tokenizer.encode(passageInput(row.text)) }.top("ignored", 3)
            assertEquals(row.verseId, found.first())
        }
    }

    @Test
    fun returnsTheAskedNumberOfDistinctVerses() {
        val found = retriever().top("agua viva", 3)
        assertEquals(3, found.size)
        assertEquals(3, found.toSet().size)
    }

    @Test
    fun askingForMoreThanTheIndexHoldsReturnsEveryVerse() {
        assertEquals(Excerpt.ROWS, retriever().top("agua viva", 100).size)
    }
}
