package io.github.gamug.evangeliza.spike

import io.github.gamug.evangeliza.core.embedding.PinnedEncoder

private const val SMALL_MODEL_BYTES = 118_322_512L
private const val BASE_MODEL_BYTES = 278_647_662L
private const val BASE_DIMENSION = 768
private const val DEFAULT_SMALL_DIR = "/data/local/tmp/evangeliza-models"
private const val DEFAULT_BASE_DIR = "/data/local/tmp/evangeliza-models-base"

/** The embedding model a benchmark run loads: file, exact size, dimension, default folder. */
enum class ModelProfile(
    val argName: String,
    val modelFile: String,
    val modelBytes: Long,
    val dimension: Int,
    val defaultDir: String
) {
    SMALL(
        "small",
        "intfloat-multilingual-e5-small_quantized.onnx",
        SMALL_MODEL_BYTES,
        PinnedEncoder.DIMENSION,
        DEFAULT_SMALL_DIR
    ),
    BASE(
        "base",
        "model_quantized.onnx",
        BASE_MODEL_BYTES,
        BASE_DIMENSION,
        DEFAULT_BASE_DIR
    );

    companion object {
        /** The profile named [name]; throws [IllegalArgumentException] for any other name. */
        fun parse(name: String): ModelProfile {
            val found = entries.firstOrNull { it.argName == name }
            require(found != null) { "model must be small or base: $name" }
            return found
        }
    }
}
