package io.github.gamug.evangeliza.indexbuilder

/** Brute-force cosine search over float embeddings (unit length vectors, so the dot product is the cosine). */
class FloatCosineScan(private val passages: EmbeddedPassages) {
    /** The best `min(n, count)` row indices: score descending, then lower index first. */
    fun top(query: FloatArray, n: Int): List<Int> {
        require(query.size == passages.dimension) {
            "query has ${query.size} values, expected ${passages.dimension}"
        }
        require(n >= 1) { "n must be at least 1: $n" }
        val scores = FloatArray(passages.count) { score(it, query) }
        return (0 until passages.count)
            .sortedWith(compareByDescending<Int> { scores[it] }.thenBy { it })
            .take(n)
    }

    private fun score(row: Int, query: FloatArray): Float {
        val offset = row * passages.dimension
        var sum = 0f
        for (j in query.indices) sum += passages.values[offset + j] * query[j]
        return sum
    }
}
