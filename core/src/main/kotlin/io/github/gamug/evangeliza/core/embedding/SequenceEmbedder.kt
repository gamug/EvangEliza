package io.github.gamug.evangeliza.core.embedding

/** Turns token ids into unit-length multilingual-e5-small embeddings through an [EncoderSession]. Synchronous. */
class SequenceEmbedder(private val session: EncoderSession) {
    init {
        check(session.inputNames == PinnedEncoder.INPUT_NAMES) {
            "Model inputs are ${session.inputNames}, expected ${PinnedEncoder.INPUT_NAMES}"
        }
    }

    /** Unit-length embedding of [tokenIds] (already tokenized, with special tokens). */
    fun embed(tokenIds: IntArray): FloatArray {
        val inputs = encoderInputs(tokenIds)
        val named =
            mapOf(
                PinnedEncoder.INPUT_IDS to inputs.inputIds,
                PinnedEncoder.ATTENTION_MASK to inputs.attentionMask,
                PinnedEncoder.TOKEN_TYPE_IDS to inputs.tokenTypeIds
            )
        val hidden = session.run(named, tokenIds.size)
        checkShape(hidden, tokenIds.size)
        return MeanPooling.poolAndNormalize(
            hidden.values,
            inputs.attentionMask,
            PinnedEncoder.DIMENSION
        )
    }

    private fun checkShape(hidden: HiddenState, tokenCount: Int) {
        val expected = longArrayOf(1, tokenCount.toLong(), PinnedEncoder.DIMENSION.toLong())
        check(hidden.shape.contentEquals(expected)) {
            "Model output shape is ${hidden.shape.contentToString()}, expected ${expected.contentToString()}"
        }
        check(hidden.values.size == tokenCount * PinnedEncoder.DIMENSION) {
            "Model output has ${hidden.values.size} values, expected ${tokenCount * PinnedEncoder.DIMENSION}"
        }
    }
}
