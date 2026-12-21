package io.github.gamug.evangeliza.core.embedding

/**
 * Tensor names and size of the pinned multilingual-e5-small export (adr-012; verified by
 * docs/spikes/rsk-014-onnx-16kb.md). Inputs are int64 [1, n]; the output is float32 [1, n, 384].
 */
object PinnedEncoder {
    const val INPUT_IDS = "input_ids"
    const val ATTENTION_MASK = "attention_mask"
    const val TOKEN_TYPE_IDS = "token_type_ids"
    const val OUTPUT = "last_hidden_state"
    const val DIMENSION = 384

    val INPUT_NAMES: Set<String> = setOf(INPUT_IDS, ATTENTION_MASK, TOKEN_TYPE_IDS)
}
