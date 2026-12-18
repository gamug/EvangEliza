package io.github.gamug.evangeliza.data.embedding

import java.io.Closeable

/** Data layer seam over the ONNX session, so the embedder logic is unit-tested without native code. */
interface EncoderSession : Closeable {
    val inputNames: Set<String>

    /** Runs one sequence; every input has shape [1, tokenCount]. Returns the raw output tensor. */
    fun run(inputs: Map<String, LongArray>, tokenCount: Int): HiddenState
}

/** Raw output tensor: its [shape] and row-major [values]. */
class HiddenState(val shape: LongArray, val values: FloatArray)
