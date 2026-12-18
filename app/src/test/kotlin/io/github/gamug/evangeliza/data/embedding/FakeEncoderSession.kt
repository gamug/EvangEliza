package io.github.gamug.evangeliza.data.embedding

import io.github.gamug.evangeliza.core.embedding.EncoderSession
import io.github.gamug.evangeliza.core.embedding.HiddenState
import io.github.gamug.evangeliza.core.embedding.PinnedEncoder

/** Records what the embedder sends and returns a configurable [HiddenState]. */
class FakeEncoderSession(
    override val inputNames: Set<String> = PinnedEncoder.INPUT_NAMES,
    var state: (Int) -> HiddenState = { tokens ->
        HiddenState(
            longArrayOf(1, tokens.toLong(), PinnedEncoder.DIMENSION.toLong()),
            FloatArray(tokens * PinnedEncoder.DIMENSION) { 1f }
        )
    }
) : EncoderSession {
    var lastInputs: Map<String, LongArray>? = null
    var lastTokenCount: Int = -1
    var lastThreadName: String? = null
    var closed = false

    override fun run(inputs: Map<String, LongArray>, tokenCount: Int): HiddenState {
        lastInputs = inputs
        lastTokenCount = tokenCount
        lastThreadName = Thread.currentThread().name
        return state(tokenCount)
    }

    override fun close() {
        closed = true
    }
}
