package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.bible.BibleCsvRow
import io.github.gamug.evangeliza.core.embedding.PinnedEncoder
import io.github.gamug.evangeliza.core.embedding.SequenceEmbedder
import io.github.gamug.evangeliza.core.index.PinnedIndexIdentity

private const val PROGRESS_INTERVAL = 2000

/** What the experiments need from the outside: Bible rows, file hashes, the tokenizer, the model and the cache. */
class ExperimentEnvironment(
    val rows: (String) -> List<BibleCsvRow>,
    val csvSha256: (String) -> String,
    val tokenize: (String) -> IntArray,
    val embedder: SequenceEmbedder,
    val cache: EmbeddingCache
)

/** The result of one variant over every requested version. */
data class VariantResult(val variant: PreprocessingVariant, val results: List<VersionResult>)

/**
 * Evaluates preprocessing variants with the same [SearchEvaluator] as the production check. Passage embeddings are
 * made once per passage format and version and kept in the cache of [env]. [log] receives ids and counts only.
 */
class PreprocessingExperimentRunner(
    private val env: ExperimentEnvironment,
    private val queries: List<EvalQuery>,
    private val settings: EvalSettings,
    private val log: (String) -> Unit = {}
) {
    /** One [VariantResult] per variant, in the order given, with the versions in the order given. */
    fun run(variants: List<PreprocessingVariant>, versions: List<String>): List<VariantResult> {
        val byVariant = HashMap<PreprocessingVariant, MutableList<VersionResult>>()
        for (version in versions) {
            val rows = env.rows(version)
            val scanner = ExactTextScanner(rows)
            for ((format, group) in variants.groupBy { it.passage }) {
                val passages = passagesOf(format, version, rows)
                for (variant in group) {
                    byVariant.getOrPut(variant) { ArrayList() } +=
                        evaluate(variant, version, rows, passages, scanner)
                }
            }
        }
        return variants.map { VariantResult(it, byVariant.getValue(it)) }
    }

    private fun evaluate(
        variant: PreprocessingVariant,
        version: String,
        rows: List<BibleCsvRow>,
        passages: EmbeddedPassages,
        scanner: ExactTextScanner
    ): VersionResult {
        val embedQuery = { query: String ->
            env.embedder.embed(env.tokenize(VariantTexts.queryInput(variant.query, query)))
        }
        val semantic =
            VariantSemanticRetriever(
                rows.map { it.verseId },
                rowSearch(variant.scoring, passages),
                embedQuery
            )
        val corpus = VersionCorpus(version, scanner.verseIds, semantic, scanner)
        return SearchEvaluator(queries, settings).evaluate(corpus)
    }

    private fun passagesOf(
        format: PassageFormat,
        version: String,
        rows: List<BibleCsvRow>
    ): EmbeddedPassages {
        val key =
            EmbeddingKey(
                format,
                version,
                env.csvSha256(version),
                PinnedIndexIdentity.V1.modelSha256
            )
        val cached = env.cache.load(key)
        if (cached != null && cached.count == rows.size) {
            log("$version ${format.id}: cached")
            return cached
        }
        val passages = embed(format, version, rows)
        env.cache.store(key, passages)
        return passages
    }

    private fun embed(
        format: PassageFormat,
        version: String,
        rows: List<BibleCsvRow>
    ): EmbeddedPassages {
        val dimension = PinnedEncoder.DIMENSION
        val values = FloatArray(rows.size * dimension)
        val inputs = VariantTexts.passageInputs(format, rows)
        for ((row, input) in inputs.withIndex()) {
            env.embedder.embed(env.tokenize(input)).copyInto(values, row * dimension)
            val done = row + 1
            if (done % PROGRESS_INTERVAL == 0) {
                log("$version ${format.id}: $done of ${rows.size} rows")
            }
        }
        return EmbeddedPassages(rows.size, dimension, values)
    }
}
