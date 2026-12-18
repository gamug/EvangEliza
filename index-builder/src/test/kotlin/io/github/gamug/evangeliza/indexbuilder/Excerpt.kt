package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.bible.BibleCsvReader
import io.github.gamug.evangeliza.core.bible.BibleCsvRow
import io.github.gamug.evangeliza.core.embedding.EncoderSession
import io.github.gamug.evangeliza.core.embedding.SequenceEmbedder
import io.github.gamug.evangeliza.core.index.PinnedIndexIdentity

/** The invented eight-row excerpt used by the builder tests. Not Bible text. */
internal object Excerpt {
    const val RESOURCE = "/determinism/excerpt.csv"
    const val ROWS = 8

    fun bytes(): ByteArray =
        requireNotNull(Excerpt::class.java.getResourceAsStream(RESOURCE)) { "missing $RESOURCE" }
            .use { it.readBytes() }

    fun rows(): List<BibleCsvRow> =
        BibleCsvReader(bytes().inputStream(), RESOURCE).use { it.rows().toList() }
}

/** Builds the excerpt index with the given tokenizer and session, under the pinned identity. */
internal fun buildExcerpt(tokenizer: PassageTokenizer, session: EncoderSession): ByteArray =
    PassageIndexBuilder(tokenizer, SequenceEmbedder(session), PinnedIndexIdentity.V1)
        .build("rvg_2004", Excerpt.rows().asSequence())
