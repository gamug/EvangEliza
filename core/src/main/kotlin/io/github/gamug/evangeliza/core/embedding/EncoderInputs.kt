package io.github.gamug.evangeliza.core.embedding

/** The three int64 inputs of the pinned e5 export for one sequence (batch 1, no padding). */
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
