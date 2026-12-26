package io.github.gamug.evangeliza.core.embedding

/**
 * Tensor names and size of the pinned multilingual-e5-base export (adr-020). Inputs are int64 [1, n]:
 * only input_ids and attention_mask, because the export has no token_type_ids input
 * (type_vocab_size 1). The output is float32 [1, n, 768].
 */
object PinnedEncoder {
    const val INPUT_IDS = "input_ids"
    const val ATTENTION_MASK = "attention_mask"

    /** Not an input of the pinned export; kept for the androidTest spike models that declare it. */
    const val TOKEN_TYPE_IDS = "token_type_ids"
    const val OUTPUT = "last_hidden_state"
    const val DIMENSION = 768

    val INPUT_NAMES: Set<String> = setOf(INPUT_IDS, ATTENTION_MASK)
}
