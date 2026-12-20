package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.search.HeapInt8Vectors
import io.github.gamug.evangeliza.core.search.Int8CosineScan
import io.github.gamug.evangeliza.core.search.Int8Quantizer

/**
 * Semantic retrieval for an experiment: [embedQuery] gives the query vector, [search] gives the nearest row indices
 * and [verseIds] (in row order) names them.
 */
class VariantSemanticRetriever(
    private val verseIds: List<VerseId>,
    private val search: (FloatArray, Int) -> List<Int>,
    private val embedQuery: (String) -> FloatArray
) : SemanticRetriever {
    override fun top(query: String, n: Int): List<VerseId> =
        search(embedQuery(query), n).map(verseIds::get)
}

/** The row search of [scoring] over [passages]: int8 as the app does it, or plain float. */
fun rowSearch(scoring: VectorScoring, passages: EmbeddedPassages): (FloatArray, Int) -> List<Int> =
    when (scoring) {
        VectorScoring.INT8 -> int8Search(passages)
        VectorScoring.FLOAT -> FloatCosineScan(passages)::top
    }

private fun int8Search(passages: EmbeddedPassages): (FloatArray, Int) -> List<Int> {
    val data = ByteArray(passages.count * passages.dimension)
    val scales = FloatArray(passages.count)
    for (row in 0 until passages.count) {
        val quantized = Int8Quantizer.quantize(passages.row(row))
        quantized.values.copyInto(data, row * passages.dimension)
        scales[row] = quantized.scale
    }
    val scan = Int8CosineScan(HeapInt8Vectors(data, scales, passages.dimension))
    return { query, n -> scan.search(query, n).map { it.index } }
}
