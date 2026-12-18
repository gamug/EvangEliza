package io.github.gamug.evangeliza.data.embedding

import io.github.gamug.evangeliza.core.embedding.MeanPooling
import io.github.gamug.evangeliza.core.embedding.encoderInputs
import java.io.Closeable
import java.io.File
import java.io.FileNotFoundException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Turns token ids into unit-length multilingual-e5-small embeddings through an [EncoderSession]. */
class OnnxEmbedder(
    private val session: EncoderSession,
    private val dispatcher: CoroutineDispatcher
) : Closeable {
    init {
        check(session.inputNames == PinnedEncoder.INPUT_NAMES) {
            "Model inputs are ${session.inputNames}, expected ${PinnedEncoder.INPUT_NAMES}"
        }
    }

    /** Unit-length embedding of [tokenIds] (already tokenized, with special tokens). Runs on the dispatcher. */
    suspend fun embed(tokenIds: IntArray): FloatArray = withContext(dispatcher) {
        val inputs = encoderInputs(tokenIds)
        val named =
            mapOf(
                PinnedEncoder.INPUT_IDS to inputs.inputIds,
                PinnedEncoder.ATTENTION_MASK to inputs.attentionMask,
                PinnedEncoder.TOKEN_TYPE_IDS to inputs.tokenTypeIds
            )
        val hidden = session.run(named, tokenIds.size)
        checkShape(hidden, tokenIds.size)
        MeanPooling.poolAndNormalize(
            hidden.values,
            inputs.attentionMask,
            PinnedEncoder.DIMENSION
        )
    }

    override fun close() {
        session.close()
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

/** Loads the model off the caller's thread. Throws [FileNotFoundException] ("MISSING: model at <path>") when absent. */
suspend fun loadOnnxEmbedder(
    modelFile: File,
    dispatcher: CoroutineDispatcher,
    openSession: (File) -> EncoderSession = { OrtEncoderSession.open(it) }
): OnnxEmbedder = withContext(dispatcher) {
    if (!modelFile.isFile || !modelFile.canRead()) {
        throw FileNotFoundException("MISSING: model at ${modelFile.path}")
    }
    OnnxEmbedder(openSession(modelFile), dispatcher)
}
