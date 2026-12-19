package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.embedding.SequenceEmbedder
import io.github.gamug.evangeliza.core.index.LoadedIndex
import io.github.gamug.evangeliza.core.search.Int8CosineScan
import io.github.gamug.evangeliza.core.tokenizer.queryInput

/**
 * Semantic retrieval over a loaded index, as the app does it: `query: ` plus the trimmed query, tokenized, embedded,
 * then an int8 cosine scan.
 */
class IndexSemanticRetriever(
    private val index: LoadedIndex,
    private val tokenize: (String) -> IntArray,
    private val embedder: SequenceEmbedder
) : SemanticRetriever {
    private val scan = Int8CosineScan(index.vectors)

    override fun top(query: String, n: Int): List<VerseId> {
        val vector = embedder.embed(tokenize(queryInput(query.trim())))
        return scan.search(vector, n).map(index::verseIdOf)
    }
}
