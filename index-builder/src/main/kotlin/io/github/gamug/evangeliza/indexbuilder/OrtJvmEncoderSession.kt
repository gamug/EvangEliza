package io.github.gamug.evangeliza.indexbuilder

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import io.github.gamug.evangeliza.core.embedding.EncoderSession
import io.github.gamug.evangeliza.core.embedding.HiddenState
import io.github.gamug.evangeliza.core.embedding.PinnedEncoder
import java.io.File
import java.nio.LongBuffer

/**
 * The only class that touches ONNX Runtime in the builder. It needs the real model, so it is excluded from the coverage
 * gate and exercised by :index-builder:indexDeterminism and the real build. One thread and sequential execution keep
 * the floating-point results stable from run to run.
 */
class OrtJvmEncoderSession private constructor(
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
        /** Opens [modelFile] with one intra-op thread, one inter-op thread and sequential execution. */
        fun open(modelFile: File): OrtJvmEncoderSession {
            val env = OrtEnvironment.getEnvironment()
            OrtSession.SessionOptions().use { options ->
                options.setIntraOpNumThreads(1)
                options.setInterOpNumThreads(1)
                options.setExecutionMode(OrtSession.SessionOptions.ExecutionMode.SEQUENTIAL)
                return OrtJvmEncoderSession(env, env.createSession(modelFile.absolutePath, options))
            }
        }
    }
}
