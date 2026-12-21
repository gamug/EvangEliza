package io.github.gamug.evangeliza.data.search.semantic

import io.github.gamug.evangeliza.core.tokenizer.queryInput
import io.github.gamug.evangeliza.data.embedding.OnnxEmbedder
import io.github.gamug.evangeliza.domain.search.semantic.QueryEncoder
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/**
 * Data layer: encodes a query with the "query: " prefix and no other change (preprocessing version 1, adr-019).
 * [tokenize] and the model both run on [dispatcher], never on the caller's thread.
 */
internal class OnnxQueryEncoder(
    private val tokenize: (String) -> IntArray,
    private val embedder: OnnxEmbedder,
    private val dispatcher: CoroutineDispatcher
) : QueryEncoder {
    override suspend fun encode(query: String): FloatArray = withContext(dispatcher) {
        embedder.embed(tokenize(queryInput(query.trim())))
    }

    override fun close() {
        embedder.close()
    }
}
