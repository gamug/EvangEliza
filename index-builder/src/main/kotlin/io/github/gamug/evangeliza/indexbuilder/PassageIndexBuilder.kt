package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.bible.BibleCsvRow
import io.github.gamug.evangeliza.core.embedding.PinnedEncoder
import io.github.gamug.evangeliza.core.embedding.SequenceEmbedder
import io.github.gamug.evangeliza.core.index.IndexContent
import io.github.gamug.evangeliza.core.index.IndexIdentity
import io.github.gamug.evangeliza.core.index.IndexRow
import io.github.gamug.evangeliza.core.index.IndexWriter
import io.github.gamug.evangeliza.core.search.Int8Quantizer
import io.github.gamug.evangeliza.core.tokenizer.passageInput

/**
 * Preprocessing version 1 (adr-019): `passage: ` plus the raw CSV text, tokenized, embedded one sequence at a time,
 * mean-pooled, normalized and quantized. The result is a pure function of the rows, the tokenizer and the model.
 */
class PassageIndexBuilder(
    private val tokenizer: PassageTokenizer,
    private val embedder: SequenceEmbedder,
    private val identity: IndexIdentity
) {
    /**
     * Returns the index file bytes for [rows], which must be in canonical verse order. [progress] receives the number
     * of rows done after each row. Throws [IllegalArgumentException] for an empty or invalid row set.
     */
    fun build(
        bibleVersion: String,
        rows: Sequence<BibleCsvRow>,
        progress: (Int) -> Unit = {}
    ): ByteArray {
        val indexRows = ArrayList<IndexRow>()
        for (row in rows) {
            val tokens = tokenizer.encode(passageInput(row.text))
            val vector = Int8Quantizer.quantize(embedder.embed(tokens))
            indexRows += IndexRow(row.verseId, vector)
            progress(indexRows.size)
        }
        return IndexWriter.encode(
            IndexContent(identity, bibleVersion, PinnedEncoder.DIMENSION, indexRows)
        )
    }
}
