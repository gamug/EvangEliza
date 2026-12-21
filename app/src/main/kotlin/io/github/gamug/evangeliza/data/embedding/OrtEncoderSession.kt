package io.github.gamug.evangeliza.data.embedding

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import io.github.gamug.evangeliza.core.embedding.EncoderSession
import io.github.gamug.evangeliza.core.embedding.HiddenState
import io.github.gamug.evangeliza.core.embedding.PinnedEncoder
import java.io.File
import java.nio.LongBuffer

/** With [OrtEnvironments], the only code that touches ONNX Runtime. Exercised on a device by the instrumented tests. */
class OrtEncoderSession private constructor(
    private val env: OrtEnvironment,
    private val session: OrtSession
) : EncoderSession {
    override val inputNames: Set<String> = session.inputNames

    override fun run(inputs: Map<String, LongArray>, tokenCount: Int): HiddenState {
        val shape = longArrayOf(1, tokenCount.toLong())
        val tensors = LinkedHashMap<String, OnnxTensor>()
        try {
            inputs.forEach { (name, ids) ->
                tensors[name] = OnnxTensor.createTensor(env, LongBuffer.wrap(ids), shape)
            }
            session.run(tensors).use { result ->
                val output = result.get(PinnedEncoder.OUTPUT).get() as OnnxTensor
                val buffer = output.floatBuffer
                val values = FloatArray(buffer.remaining())
                buffer.get(values)
                return HiddenState(output.info.shape, values)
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
        /** Opens [modelFile]. [intraOpThreads] > 0 sets ORT's intra-op thread count; 0 keeps its default. */
        fun open(modelFile: File, intraOpThreads: Int = 0): OrtEncoderSession {
            val env = OrtEnvironments.shared()
            OrtSession.SessionOptions().use { options ->
                if (intraOpThreads > 0) options.setIntraOpNumThreads(intraOpThreads)
                return OrtEncoderSession(env, env.createSession(modelFile.absolutePath, options))
            }
        }
    }
}
