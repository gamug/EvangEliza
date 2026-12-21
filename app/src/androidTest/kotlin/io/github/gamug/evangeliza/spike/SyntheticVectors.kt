package io.github.gamug.evangeliza.spike

import io.github.gamug.evangeliza.core.search.Int8Quantizer
import java.io.BufferedOutputStream
import java.io.File
import java.util.Random
import kotlin.math.sqrt

/**
 * Throwaway test file, not the WI-021 index format: raw `count * dimension` int8 bytes, no header,
 * one random unit Gaussian vector (quantized) after another.
 */
object SyntheticVectors {
    /** Writes [file] and returns the per-vector scales. */
    fun write(file: File, count: Int, dimension: Int, seed: Long): FloatArray {
        file.parentFile?.mkdirs()
        val random = Random(seed)
        val scales = FloatArray(count)
        BufferedOutputStream(file.outputStream(), BUFFER_BYTES).use { out ->
            val vector = FloatArray(dimension)
            for (i in 0 until count) {
                fillUnitGaussian(random, vector)
                val quantized = Int8Quantizer.quantize(vector)
                scales[i] = quantized.scale
                out.write(quantized.values)
            }
        }
        return scales
    }

    private fun fillUnitGaussian(random: Random, vector: FloatArray) {
        var sum = 0.0
        for (j in vector.indices) {
            val x = random.nextGaussian()
            vector[j] = x.toFloat()
            sum += x * x
        }
        val norm = sqrt(sum).toFloat()
        for (j in vector.indices) vector[j] /= norm
    }

    private const val BUFFER_BYTES = 1 shl 16
}
