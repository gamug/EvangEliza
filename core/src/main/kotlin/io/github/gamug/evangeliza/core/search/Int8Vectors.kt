package io.github.gamug.evangeliza.core.search

/** Read-only int8 vectors, row-major, [dimension] bytes each, with one scale per vector. */
sealed interface Int8Vectors {
    val count: Int
    val dimension: Int

    fun scale(index: Int): Float

    /** out[i] = integer dot product of vector i with [query]. Needs query.size == dimension and out.size == count. */
    fun dotAll(query: ByteArray, out: IntArray)
}

internal fun checkScales(scales: FloatArray, dimension: Int) {
    require(dimension > 0) { "dimension must be positive: $dimension" }
    require(scales.all { it.isFinite() && it >= 0f }) { "every scale must be finite and >= 0" }
}

internal fun checkDotArguments(vectors: Int8Vectors, query: ByteArray, out: IntArray) {
    require(query.size == vectors.dimension) {
        "query has ${query.size} values, expected ${vectors.dimension}"
    }
    require(out.size == vectors.count) { "out has ${out.size} slots, expected ${vectors.count}" }
}

internal fun dot(data: ByteArray, offset: Int, query: ByteArray): Int {
    var acc = 0
    for (j in query.indices) {
        acc += data[offset + j] * query[j]
    }
    return acc
}
