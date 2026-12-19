package io.github.gamug.evangeliza.data.search.semantic

import io.github.gamug.evangeliza.core.embedding.EncoderSession
import io.github.gamug.evangeliza.core.tokenizer.E5TokenizerLoader
import io.github.gamug.evangeliza.data.embedding.OnnxEmbedder
import io.github.gamug.evangeliza.data.embedding.OrtEncoderSession
import io.github.gamug.evangeliza.domain.search.semantic.LoadOutcome
import io.github.gamug.evangeliza.domain.search.semantic.QueryEncoder
import io.github.gamug.evangeliza.domain.search.semantic.SearchModelLoader
import io.github.gamug.evangeliza.domain.search.semantic.UnavailableReason
import io.github.gamug.evangeliza.domain.search.semantic.closeQuietly
import java.io.File
import java.io.FileNotFoundException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** ONNX Runtime threads for a query; two keep the phone responsive while it embeds (RSK-001). */
internal const val ORT_THREADS = 2

/** Data layer: installs the files, then opens the tokenizer and the model session. Nothing here throws. */
internal class FileSearchModelLoader(
    private val store: SearchAssetStore,
    private val ioDispatcher: CoroutineDispatcher,
    private val embedDispatcher: CoroutineDispatcher,
    private val openSession: (File) -> EncoderSession = { OrtEncoderSession.open(it, ORT_THREADS) }
) : SearchModelLoader {
    override suspend fun load(repair: Boolean): LoadOutcome<QueryEncoder> =
        withContext(ioDispatcher) {
            store.ensureInstalled(repair).modelFailure ?: open()
        }

    private fun open(): LoadOutcome<QueryEncoder> {
        val tokenizer = attempt({ E5TokenizerLoader.fromModelDir(store.modelDir) }) {
            if (it is FileNotFoundException) {
                UnavailableReason.MODEL_MISSING
            } else {
                UnavailableReason.TOKENIZER_DAMAGED
            }
        }
        return when (tokenizer) {
            is LoadOutcome.Failed -> tokenizer

            is LoadOutcome.Loaded -> {
                val embedder = attempt({ embedder() }) { UnavailableReason.MODEL_DAMAGED }
                when (embedder) {
                    is LoadOutcome.Failed -> embedder

                    is LoadOutcome.Loaded -> LoadOutcome.Loaded(
                        OnnxQueryEncoder(tokenizer.value::encode, embedder.value, embedDispatcher)
                    )
                }
            }
        }
    }

    // The session is closed again when the embedder refuses it, for example because of its input names.
    private fun embedder(): OnnxEmbedder {
        val session = openSession(File(store.modelDir, MODEL_FILE))
        return runCatching { OnnxEmbedder(session, embedDispatcher) }
            .onFailure { session.closeQuietly() }
            .getOrThrow()
    }

    private fun <T> attempt(
        block: () -> T,
        reasonOf: (Throwable) -> UnavailableReason
    ): LoadOutcome<T> = runCatching(block).fold(
        { LoadOutcome.Loaded(it) },
        { LoadOutcome.Failed(reasonOf(it)) }
    )
}
