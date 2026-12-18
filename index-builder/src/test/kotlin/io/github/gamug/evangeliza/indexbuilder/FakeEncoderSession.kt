package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.embedding.EncoderSession
import io.github.gamug.evangeliza.core.embedding.HiddenState
import io.github.gamug.evangeliza.core.embedding.PinnedEncoder

/** Invented encoder: every hidden value is a pure integer function of the token id and the dimension. */
class FakeEncoderSession : EncoderSession {
    override val inputNames: Set<String> = PinnedEncoder.INPUT_NAMES
    var closed = false
        private set
    var runs = 0
        private set

    override fun run(inputs: Map<String, LongArray>, tokenCount: Int): HiddenState {
        runs++
        val ids = requireNotNull(inputs[PinnedEncoder.INPUT_IDS])
        val dimension = PinnedEncoder.DIMENSION
        val values =
            FloatArray(tokenCount * dimension) {
                val token = ids[it / dimension]
                val d = it % dimension
                ((token * TOKEN_STEP + d * DIMENSION_STEP) % MODULUS - HALF) / HALF.toFloat()
            }
        return HiddenState(longArrayOf(1, tokenCount.toLong(), dimension.toLong()), values)
    }

    override fun close() {
        closed = true
    }

    private companion object {
        const val TOKEN_STEP = 31L
        const val DIMENSION_STEP = 17L
        const val MODULUS = 101L
        const val HALF = 50L
    }
}
