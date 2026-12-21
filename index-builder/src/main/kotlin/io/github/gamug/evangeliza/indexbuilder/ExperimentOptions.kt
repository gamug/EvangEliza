package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.ranking.ExactRanks
import java.io.File

/** Where the experiments read and write. */
data class ExperimentPaths(
    val queriesFile: File,
    val bibleDir: File,
    val modelDir: File,
    val cacheDir: File,
    val reportDir: File
)

/** Everything `:index-builder:evaluatePreprocessing` needs. [versions] and [variants] are in report order. */
data class ExperimentOptions(
    val paths: ExperimentPaths,
    val versions: List<String>,
    val variants: List<PreprocessingVariant>,
    val settings: EvalSettings
) {
    companion object {
        private const val QUERIES = "--queries"
        private const val BIBLE_DIR = "--bible-dir"
        private const val MODEL_DIR = "--model-dir"
        private const val CACHE_DIR = "--cache-dir"
        private const val REPORT_DIR = "--report-dir"
        private const val VERSIONS = "--versions"
        private const val VARIANTS = "--variants"
        private const val RRF_K = "--rrf-k"
        private const val EXACT_RANKS = "--exact-ranks"
        private const val SEMANTIC_TOP_N = "--semantic-top-n"
        private const val EXACT_LIMIT = "--exact-limit"
        private val KNOWN =
            setOf(
                QUERIES,
                BIBLE_DIR,
                MODEL_DIR,
                CACHE_DIR,
                REPORT_DIR,
                VERSIONS,
                VARIANTS,
                RRF_K,
                EXACT_RANKS,
                SEMANTIC_TOP_N,
                EXACT_LIMIT
            )

        /**
         * Parses `--name value` pairs. Every option is required. Throws [IllegalArgumentException] for an unknown,
         * repeated or missing option, an odd argument count, or a value that is not valid.
         */
        fun parse(args: List<String>): ExperimentOptions {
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
            val variants = required(VARIANTS).split(',').map { PreprocessingVariant.fromId(it) }
            require(variants.toSet().size == variants.size) { "variants must not repeat" }
            val ranks = ExactRanks.entries.firstOrNull { it.name == required(EXACT_RANKS) }
            requireNotNull(ranks) { "$EXACT_RANKS must be one of ${ExactRanks.entries}" }
            val paths =
                ExperimentPaths(
                    File(required(QUERIES)),
                    File(required(BIBLE_DIR)),
                    File(required(MODEL_DIR)),
                    File(required(CACHE_DIR)),
                    File(required(REPORT_DIR))
                )
            val settings =
                EvalSettings(
                    positive(RRF_K),
                    ranks,
                    positive(SEMANTIC_TOP_N),
                    positive(EXACT_LIMIT)
                )
            return ExperimentOptions(paths, versions, variants, settings)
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
