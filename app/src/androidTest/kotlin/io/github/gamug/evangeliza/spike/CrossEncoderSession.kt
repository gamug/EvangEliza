package io.github.gamug.evangeliza.spike

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import io.github.gamug.evangeliza.core.embedding.PinnedEncoder
import io.github.gamug.evangeliza.data.embedding.OrtEnvironments
import java.io.Closeable
import java.io.File
import java.nio.LongBuffer

private const val LOGITS = "logits"

/** A cross-encoder (reranker) session that scores a [PairBatch]. */
class CrossEncoderSession private constructor(
    private val env: OrtEnvironment,
    private val session: OrtSession
) : Closeable {
    val inputNames: Set<String> = session.inputNames

    init {
        check(
            PinnedEncoder.INPUT_IDS in inputNames &&
                PinnedEncoder.ATTENTION_MASK in inputNames &&
                PinnedEncoder.INPUT_NAMES.containsAll(inputNames)
        ) {
            "Reranker inputs are $inputNames; see docs/ENVIRONMENT.md, " +
                "section \"Search latency benchmark (RSK-001)\""
        }
        check(LOGITS in session.outputNames) {
            "Reranker outputs are ${session.outputNames}, expected $LOGITS"
        }
    }

    /** One relevance score per row of [batch]; fails when the output shape or a value is wrong. */
    fun score(batch: PairBatch): FloatArray {
        val shape = longArrayOf(batch.rows.toLong(), batch.width.toLong())
        val tensors = LinkedHashMap<String, OnnxTensor>()
        try {
            tensors[PinnedEncoder.INPUT_IDS] =
                OnnxTensor.createTensor(env, LongBuffer.wrap(batch.ids), shape)
            tensors[PinnedEncoder.ATTENTION_MASK] =
                OnnxTensor.createTensor(env, LongBuffer.wrap(batch.mask), shape)
            if (PinnedEncoder.TOKEN_TYPE_IDS in inputNames) {
                val zeros = LongArray(batch.ids.size)
                tensors[PinnedEncoder.TOKEN_TYPE_IDS] =
                    OnnxTensor.createTensor(env, LongBuffer.wrap(zeros), shape)
            }
            session.run(tensors).use { result ->
                val output = result.get(LOGITS).get() as OnnxTensor
                val buffer = output.floatBuffer
                val scores = FloatArray(buffer.remaining())
                buffer.get(scores)
                val expected = longArrayOf(batch.rows.toLong(), 1)
                check(output.info.shape.contentEquals(expected)) {
                    "Reranker output shape is ${output.info.shape.contentToString()}, " +
                        "expected ${expected.contentToString()}"
                }
                check(scores.all { it.isFinite() }) { "Reranker returned a non-finite score" }
                return scores
            }
        } finally {
            tensors.values.forEach { it.close() }
        }
    }

    /** Closes the session only; the shared [OrtEnvironment] is never closed. */
    override fun close() {
        session.close()
    }

    companion object {
        /** Opens [modelFile]; [intraOpThreads] > 0 sets ORT's intra-op thread count. */
        fun open(modelFile: File, intraOpThreads: Int = 0): CrossEncoderSession {
            val env = OrtEnvironments.shared()
            OrtSession.SessionOptions().use { options ->
                if (intraOpThreads > 0) options.setIntraOpNumThreads(intraOpThreads)
                return CrossEncoderSession(env, env.createSession(modelFile.absolutePath, options))
            }
        }
    }
}
