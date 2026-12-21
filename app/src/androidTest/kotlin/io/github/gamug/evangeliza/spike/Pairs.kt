package io.github.gamug.evangeliza.spike

private const val MIN_IDS = 2
private const val MIN_MAX_LENGTH = 6
private const val SEPARATORS = 2

/** A padded batch of token pairs: [ids] and [mask] are row-major, [rows] x [width]. */
class PairBatch(val rows: Int, val width: Int, val ids: LongArray, val mask: LongArray)

/** Builds query and passage pairs for a cross-encoder from ids that carry bos and eos. */
object Pairs {
    /**
     * Joins [query] and [passage] (both `<s> ids </s>`) as `<s> q </s></s> p </s>`, at most
     * [maxLength] ids. A long query is cut to half of [maxLength], then the passage fills the rest.
     */
    fun pair(query: IntArray, passage: IntArray, sepId: Int, maxLength: Int): IntArray {
        require(query.size >= MIN_IDS && passage.size >= MIN_IDS) { "bos and eos are required" }
        require(maxLength >= MIN_MAX_LENGTH) { "maxLength must be at least $MIN_MAX_LENGTH" }
        val half = maxLength / 2
        val head =
            if (query.size > half) {
                query.copyOfRange(0, half - 1) + query.last()
            } else {
                query
            }
        val room = maxLength - head.size - SEPARATORS
        val body = passage.copyOfRange(1, passage.size - 1)
        val kept = body.copyOfRange(0, minOf(body.size, room))
        return head + sepId + kept + passage.last()
    }

    /** Pads [pairs] with [padId] to the longest one; the mask is 1 on real tokens. */
    fun batch(pairs: List<IntArray>, padId: Int): PairBatch {
        require(pairs.isNotEmpty()) { "pairs must not be empty" }
        val width = pairs.maxOf { it.size }
        val ids = LongArray(pairs.size * width) { padId.toLong() }
        val mask = LongArray(pairs.size * width)
        pairs.forEachIndexed { row, pair ->
            pair.forEachIndexed { column, id ->
                ids[row * width + column] = id.toLong()
                mask[row * width + column] = 1L
            }
        }
        return PairBatch(pairs.size, width, ids, mask)
    }
}
