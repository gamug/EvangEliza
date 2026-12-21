package io.github.gamug.evangeliza.spike

import io.github.gamug.evangeliza.core.embedding.EncoderSession
import io.github.gamug.evangeliza.core.embedding.HiddenState
import io.github.gamug.evangeliza.core.embedding.MeanPooling
import io.github.gamug.evangeliza.core.embedding.PinnedEncoder
import io.github.gamug.evangeliza.core.embedding.encoderInputs
import io.github.gamug.evangeliza.data.embedding.OnnxEmbedder
import io.github.gamug.evangeliza.data.embedding.OrtEncoderSession
import io.github.gamug.evangeliza.data.embedding.loadOnnxEmbedder
import java.io.Closeable
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

/** An embedder the benchmark can time, whatever the model dimension. */
interface BenchEmbedder : Closeable {
    val inputNames: Set<String>

    fun embed(tokenIds: IntArray): FloatArray
}

/** The production embedder of the small model, called exactly as the app calls it. */
class SmallEmbedder(private val onnx: OnnxEmbedder) : BenchEmbedder {
    override val inputNames: Set<String> = PinnedEncoder.INPUT_NAMES

    override fun embed(tokenIds: IntArray): FloatArray = runBlocking { onnx.embed(tokenIds) }

    override fun close() = onnx.close()
}

/** An embedder of any model with [dimension], built on the dimension-free session and pooling. */
class ProfileEmbedder(private val session: EncoderSession, private val dimension: Int) :
    BenchEmbedder {
    override val inputNames: Set<String> = session.inputNames

    init {
        check(
            PinnedEncoder.INPUT_IDS in inputNames &&
                PinnedEncoder.ATTENTION_MASK in inputNames &&
                PinnedEncoder.INPUT_NAMES.containsAll(inputNames)
        ) {
            "Model inputs are $inputNames; see docs/ENVIRONMENT.md, " +
                "section \"Search latency benchmark (RSK-001)\""
        }
    }

    override fun embed(tokenIds: IntArray): FloatArray = runBlocking {
        withContext(Dispatchers.Default) {
            val inputs = encoderInputs(tokenIds)
            val named =
                mapOf(
                    PinnedEncoder.INPUT_IDS to inputs.inputIds,
                    PinnedEncoder.ATTENTION_MASK to inputs.attentionMask,
                    PinnedEncoder.TOKEN_TYPE_IDS to inputs.tokenTypeIds
                ).filterKeys { it in inputNames }
            val hidden = session.run(named, tokenIds.size)
            checkShape(hidden, tokenIds.size)
            MeanPooling.poolAndNormalize(hidden.values, inputs.attentionMask, dimension)
        }
    }

    override fun close() = session.close()

    private fun checkShape(hidden: HiddenState, tokenCount: Int) {
        val expected = longArrayOf(1, tokenCount.toLong(), dimension.toLong())
        check(hidden.shape.contentEquals(expected)) {
            "Model output shape is ${hidden.shape.contentToString()}, " +
                "expected ${expected.contentToString()}"
        }
        check(hidden.values.size == tokenCount * dimension) {
            "Model output has ${hidden.values.size} values, expected ${tokenCount * dimension}"
        }
    }
}

/** Opens the embedder of a [ModelProfile]. */
object BenchEmbedders {
    fun load(profile: ModelProfile, modelFile: File, ortThreads: Int): BenchEmbedder =
        when (profile) {
            ModelProfile.SMALL ->
                SmallEmbedder(
                    runBlocking {
                        loadOnnxEmbedder(modelFile, Dispatchers.Default) {
                            OrtEncoderSession.open(it, ortThreads)
                        }
                    }
                )

            ModelProfile.BASE ->
                ProfileEmbedder(OrtEncoderSession.open(modelFile, ortThreads), profile.dimension)
        }
}
