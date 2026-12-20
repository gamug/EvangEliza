package io.github.gamug.evangeliza.spike

import io.github.gamug.evangeliza.core.tokenizer.E5Tokenizer

/** Counts and timings of one rerank call; times are nanoseconds. */
class RerankSample(
    val candidates: Int,
    val pairTokensMax: Int,
    val pairTokensSum: Long,
    val truncatedPairs: Int,
    val tokenizeNs: Long,
    val inferNs: Long
) {
    val totalNs: Long get() = tokenizeNs + inferNs
}

/** Scores the first candidate passages against a query with a cross-encoder. */
class Reranker(
    private val tokenizer: E5Tokenizer,
    private val session: CrossEncoderSession,
    private val passages: List<String>,
    private val batchSize: Int,
    private val maxLength: Int
) {
    /** Reranks the first [candidates] passages for [query]; the query has no `query: ` prefix. */
    fun rerank(query: String, candidates: Int): RerankSample {
        require(candidates in 1..passages.size) { "candidates must be in 1..${passages.size}" }
        var truncated = 0
        val pairs =
            timed {
                val queryIds = tokenizer.encode(query)
                passages.take(candidates).map { passage ->
                    val passageIds = tokenizer.encode(passage)
                    if (queryIds.size + passageIds.size > maxLength) truncated++
                    Pairs.pair(queryIds, passageIds, tokenizer.eosId, maxLength)
                }
            }
        val infer =
            timed {
                val scores = ArrayList<Float>(candidates)
                pairs.value.chunked(if (batchSize == 0) candidates else batchSize).forEach {
                    session.score(Pairs.batch(it, PAD_ID)).forEach(scores::add)
                }
                scores.indices.sortedByDescending { scores[it] }
            }
        check(infer.value.size == candidates) { "Reranker returned ${infer.value.size} scores" }
        return RerankSample(
            candidates = candidates,
            pairTokensMax = pairs.value.maxOf { it.size },
            pairTokensSum = pairs.value.sumOf { it.size.toLong() },
            truncatedPairs = truncated,
            tokenizeNs = pairs.ns,
            inferNs = infer.ns
        )
    }

    private companion object {
        const val PAD_ID = 1
    }
}
