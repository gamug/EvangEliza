package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.ranking.ExactRanks
import io.github.gamug.evangeliza.core.ranking.ReciprocalRankFusion
import java.io.File

/** Number of verses of the answer that count for a hit (AC-FR013-02: top 5). */
const val EVAL_TOP_K = 5

/** Semantic list length fed to the fusion, as the app uses it. */
const val DEFAULT_SEMANTIC_TOP_N = 15

/** Exact-text list length fed to the fusion, as the app uses it. */
const val DEFAULT_EXACT_LIMIT = 15

/** Most distinct words an exact query may have. Mirrors `ExactSearchLimits.MAX_QUERY_WORDS` in the app. */
const val MAX_QUERY_WORDS = 32

/** The knobs of the hybrid retrieval that TASK-091 tunes. */
data class EvalSettings(
    val rrfK: Int = ReciprocalRankFusion.DEFAULT_K,
    val exactRanks: ExactRanks = ExactRanks.TIED,
    val semanticTopN: Int = DEFAULT_SEMANTIC_TOP_N,
    val exactLimit: Int = DEFAULT_EXACT_LIMIT
) {
    init {
        require(rrfK >= 1) { "rrfK must be at least 1: $rrfK" }
        require(semanticTopN >= 1) { "semanticTopN must be at least 1: $semanticTopN" }
        require(exactLimit >= 1) { "exactLimit must be at least 1: $exactLimit" }
    }
}

/** Where the evaluation reads and writes. */
data class EvalPaths(
    val queriesFile: File,
    val bibleDir: File,
    val modelDir: File,
    val indexDir: File,
    val reportFile: File
)

/** Everything `:index-builder:evaluateSearch` needs. [versions] are in report order. */
data class EvalOptions(
    val paths: EvalPaths,
    val versions: List<String>,
    val settings: EvalSettings,
    val failOnMiss: Boolean
) {
    companion object {
        private const val QUERIES = "--queries"
        private const val BIBLE_DIR = "--bible-dir"
        private const val MODEL_DIR = "--model-dir"
        private const val INDEX_DIR = "--index-dir"
        private const val VERSIONS = "--versions"
        private const val REPORT_FILE = "--report-file"
        private const val RRF_K = "--rrf-k"
        private const val EXACT_RANKS = "--exact-ranks"
        private const val SEMANTIC_TOP_N = "--semantic-top-n"
        private const val EXACT_LIMIT = "--exact-limit"
        private const val FAIL_ON_MISS = "--fail-on-miss"
        private val KNOWN =
            setOf(
                QUERIES,
                BIBLE_DIR,
                MODEL_DIR,
                INDEX_DIR,
                VERSIONS,
                REPORT_FILE,
                RRF_K,
                EXACT_RANKS,
                SEMANTIC_TOP_N,
                EXACT_LIMIT,
                FAIL_ON_MISS
            )

        /**
         * Parses `--name value` pairs. Every option is required. Throws [IllegalArgumentException] for an unknown,
         * repeated or missing option, an odd argument count, or a value that is not valid.
         */
        fun parse(args: List<String>): EvalOptions {
            val values = pair(args)
            fun required(name: String) = requireNotNull(values[name]) { "missing option $name" }
            fun positive(name: String): Int {
                val number = required(name).toIntOrNull()
                require(number != null && number >= 1) { "$name must be a whole number from 1" }
                return number
            }
            val versions = required(VERSIONS).split(',')
            require(versions.all { it in SUPPORTED_VERSIONS }) {
                "versions must be from $SUPPORTED_VERSIONS"
            }
            require(versions.toSet().size == versions.size) { "versions must not repeat" }
            val ranks = ExactRanks.entries.firstOrNull { it.name == required(EXACT_RANKS) }
            requireNotNull(ranks) { "$EXACT_RANKS must be one of ${ExactRanks.entries}" }
            val failOnMiss = required(FAIL_ON_MISS).toBooleanStrictOrNull()
            requireNotNull(failOnMiss) { "$FAIL_ON_MISS must be true or false" }
            val paths =
                EvalPaths(
                    File(required(QUERIES)),
                    File(required(BIBLE_DIR)),
                    File(required(MODEL_DIR)),
                    File(required(INDEX_DIR)),
                    File(required(REPORT_FILE))
                )
            val settings =
                EvalSettings(
                    positive(RRF_K),
                    ranks,
                    positive(SEMANTIC_TOP_N),
                    positive(EXACT_LIMIT)
                )
            return EvalOptions(paths, versions, settings, failOnMiss)
        }

        private fun pair(args: List<String>): Map<String, String> {
            require(args.size % 2 == 0) { "every option needs a value" }
            val values = HashMap<String, String>()
            for (i in args.indices step 2) {
                require(args[i] in KNOWN) { "unknown option ${args[i]}" }
                require(values.put(args[i], args[i + 1]) == null) { "repeated option ${args[i]}" }
            }
            return values
        }
    }
}
