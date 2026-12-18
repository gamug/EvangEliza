package io.github.gamug.evangeliza.core.search

/** Brute-force int8 cosine search: quantize the query, take every dot product, keep the top k. */
class Int8CosineScan(private val vectors: Int8Vectors) {
    /** [query] must be unit length with `vectors.dimension` values. Score approximates cosine. */
    fun search(query: FloatArray, k: Int): List<SearchHit> {
        require(query.size == vectors.dimension) {
            "query has ${query.size} values, expected ${vectors.dimension}"
        }
        val quantized = Int8Quantizer.quantize(query)
        val dots = IntArray(vectors.count)
        vectors.dotAll(quantized.values, dots)
        return TopK.select(dots, vectors, quantized.scale, k)
    }
}
