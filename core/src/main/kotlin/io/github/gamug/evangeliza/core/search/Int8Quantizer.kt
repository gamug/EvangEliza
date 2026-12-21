package io.github.gamug.evangeliza.core.search

import kotlin.math.abs

private const val INT8_MAX = 127

/** Symmetric int8 quantization with one scale per vector. */
object Int8Quantizer {
    /**
     * scale = maxAbs / 127; each value is rounded and clamped to [-127, 127], so -128 is never produced.
     * An all-zero vector gives scale 0 and all zeros. Empty or non-finite input throws [IllegalArgumentException].
     */
    fun quantize(vector: FloatArray): QuantizedVector {
        require(vector.isNotEmpty()) { "vector must not be empty" }
        var maxAbs = 0f
        for (x in vector) {
            require(x.isFinite()) { "vector contains a non-finite value" }
            maxAbs = maxOf(maxAbs, abs(x))
        }
        if (maxAbs == 0f) return QuantizedVector(ByteArray(vector.size), 0f)
        val scale = maxAbs / INT8_MAX
        val values = ByteArray(vector.size)
        for (i in vector.indices) {
            val q = Math.round(vector[i] / scale).coerceIn(-INT8_MAX, INT8_MAX)
            values[i] = q.toByte()
        }
        return QuantizedVector(values, scale)
    }
}
