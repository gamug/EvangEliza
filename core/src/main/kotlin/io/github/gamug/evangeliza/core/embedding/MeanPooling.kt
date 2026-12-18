package io.github.gamug.evangeliza.core.embedding

import kotlin.math.sqrt

/** Masked mean pooling followed by L2 normalization (the e5 model card's average_pool plus normalize). */
object MeanPooling {
    /**
     * [hidden] is row-major [tokens x dimension] (tokens = attentionMask.size).
     * Returns the mean of the rows whose mask is 1, scaled to unit L2 length.
     * Throws [IllegalArgumentException]: dimension <= 0, size mismatch, no masked token,
     * non-finite value, or zero vector.
     */
    fun poolAndNormalize(hidden: FloatArray, attentionMask: LongArray, dimension: Int): FloatArray {
        require(dimension > 0) { "dimension must be positive: $dimension" }
        require(hidden.size.toLong() == attentionMask.size.toLong() * dimension) {
            "hidden has ${hidden.size} values, expected ${attentionMask.size} x $dimension"
        }
        val sums = DoubleArray(dimension)
        var masked = 0
        for (token in attentionMask.indices) {
            if (attentionMask[token] == 1L) {
                masked++
                val offset = token * dimension
                for (d in 0 until dimension) {
                    sums[d] += hidden[offset + d].toDouble()
                }
            }
        }
        require(masked > 0) { "attentionMask has no masked token" }
        return normalize(sums, masked)
    }

    private fun normalize(sums: DoubleArray, masked: Int): FloatArray {
        var squares = 0.0
        for (i in sums.indices) {
            sums[i] /= masked
            squares += sums[i] * sums[i]
        }
        require(squares.isFinite()) { "hidden contains a non-finite value" }
        val norm = sqrt(squares)
        require(norm > 0.0) { "pooled vector has zero length" }
        return FloatArray(sums.size) { (sums[it] / norm).toFloat() }
    }
}
