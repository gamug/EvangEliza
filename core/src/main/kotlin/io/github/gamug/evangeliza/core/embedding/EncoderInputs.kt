package io.github.gamug.evangeliza.core.embedding

/**
 * The int64 inputs for one sequence (batch 1, no padding). Token types are all 0 and are only sent to
 * exports that declare token_type_ids (androidTest spike profiles); the pinned base export does not (adr-020).
 */
class EncoderInputs(
    val inputIds: LongArray,
    val attentionMask: LongArray,
    val tokenTypeIds: LongArray
)

/** Ids as longs, mask all 1, token types all 0. Throws [IllegalArgumentException] when [tokenIds] is empty. */
fun encoderInputs(tokenIds: IntArray): EncoderInputs {
    require(tokenIds.isNotEmpty()) { "tokenIds must not be empty" }
    return EncoderInputs(
        inputIds = LongArray(tokenIds.size) { tokenIds[it].toLong() },
        attentionMask = LongArray(tokenIds.size) { 1L },
        tokenTypeIds = LongArray(tokenIds.size)
    )
}
