package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.ranking.ReciprocalRankFusion

/** The vector side of retrieval: the [n] nearest verses of a query, best first. */
fun interface SemanticRetriever {
    fun top(query: String, n: Int): List<VerseId>
}

/** The exact-text side of retrieval: up to [limit] verses holding every query word, in Bible order. */
fun interface ExactRetriever {
    fun matches(query: String, limit: Int): List<VerseId>
}

/** Which retrieval is scored. */
enum class EvalMode { HYBRID, SEMANTIC, EXACT }

/** The mode that decides AC-FR013-02. The other two are informational. */
val HEADLINE_MODE: EvalMode = EvalMode.HYBRID

/** One Bible version ready to evaluate: the verse ids it has and its two retrievers. */
data class VersionCorpus(
    val version: String,
    val available: Set<VerseId>,
    val semantic: SemanticRetriever,
    val exact: ExactRetriever
)

/** The result of one scored query: the ids that count, and the verses retrieved (at most [EVAL_TOP_K]). */
data class QueryOutcome(
    val query: EvalQuery,
    val scoredIds: List<VerseId>,
    val top: List<VerseId>
) {
    val hit: Boolean get() = top.any { it in scoredIds }
}

/** All scored queries of one mode. */
data class ModeResult(val mode: EvalMode, val outcomes: List<QueryOutcome>) {
    val scored: Int get() = outcomes.size
    val hits: Int get() = outcomes.count { it.hit }
    val misses: List<QueryOutcome> get() = outcomes.filterNot { it.hit }
    val passed: Boolean get() = misses.isEmpty()
}

/** The result of one version. [unscored] queries had no expected id in the version. */
data class VersionResult(
    val version: String,
    val unscored: List<EvalQuery>,
    val modes: List<ModeResult>
) {
    fun mode(mode: EvalMode): ModeResult = modes.first { it.mode == mode }
}

/** True when every version passes [mode]. */
fun allPassed(results: List<VersionResult>, mode: EvalMode): Boolean =
    results.all { it.mode(mode).passed }

/** Scores the approved queries against one version with each retrieval mode (AC-FR013-02). */
class SearchEvaluator(private val queries: List<EvalQuery>, private val settings: EvalSettings) {
    fun evaluate(corpus: VersionCorpus): VersionResult {
        val unscored = ArrayList<EvalQuery>()
        val perMode = EvalMode.entries.associateWith { ArrayList<QueryOutcome>() }
        for (query in queries) {
            val scoredIds = query.expected.filter { it in corpus.available }
            if (scoredIds.isEmpty()) {
                unscored += query
            } else {
                val semanticN = maxOf(settings.semanticTopN, EVAL_TOP_K)
                val exactN = maxOf(settings.exactLimit, EVAL_TOP_K)
                val semantic = corpus.semantic.top(query.query, semanticN)
                val exact = corpus.exact.matches(query.query, exactN)
                for ((mode, outcomes) in perMode) {
                    outcomes += QueryOutcome(query, scoredIds, topOf(mode, semantic, exact))
                }
            }
        }
        return VersionResult(
            corpus.version,
            unscored,
            EvalMode.entries.map { ModeResult(it, perMode.getValue(it)) }
        )
    }

    private fun topOf(
        mode: EvalMode,
        semantic: List<VerseId>,
        exact: List<VerseId>
    ): List<VerseId> = when (mode) {
        EvalMode.SEMANTIC -> semantic.take(EVAL_TOP_K)

        EvalMode.EXACT -> exact.take(EVAL_TOP_K)

        EvalMode.HYBRID ->
            ReciprocalRankFusion.fuse(
                semantic.take(settings.semanticTopN),
                exact.take(settings.exactLimit),
                EVAL_TOP_K,
                settings.rrfK,
                settings.exactRanks
            ).map { it.id }
    }
}
