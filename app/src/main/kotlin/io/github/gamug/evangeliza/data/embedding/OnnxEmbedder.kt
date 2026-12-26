package io.github.gamug.evangeliza.data.embedding

import io.github.gamug.evangeliza.core.embedding.EncoderSession
import io.github.gamug.evangeliza.core.embedding.SequenceEmbedder
import java.io.Closeable
import java.io.File
import java.io.FileNotFoundException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** Turns token ids into unit-length multilingual-e5-base (adr-020) embeddings through an [EncoderSession]. */
class OnnxEmbedder(
    private val session: EncoderSession,
    private val dispatcher: CoroutineDispatcher
) : Closeable {
    private val embedder = SequenceEmbedder(session)

    /** Unit-length embedding of [tokenIds] (already tokenized, with special tokens). Runs on the dispatcher. */
    suspend fun embed(tokenIds: IntArray): FloatArray = withContext(dispatcher) {
        embedder.embed(tokenIds)
    }

    override fun close() {
        session.close()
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
