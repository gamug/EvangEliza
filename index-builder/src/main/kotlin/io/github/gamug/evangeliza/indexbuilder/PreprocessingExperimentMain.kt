package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.bible.BibleCsvReader
import io.github.gamug.evangeliza.core.embedding.SequenceEmbedder
import io.github.gamug.evangeliza.core.hash.Sha256
import io.github.gamug.evangeliza.core.tokenizer.E5TokenizerLoader
import java.io.File
import java.io.FileInputStream

/**
 * Entry point of `:index-builder:evaluatePreprocessing`. Needs the real model and the Bible CSV files, so the gate
 * never runs it. Setup errors propagate and end the run with a nonzero exit code.
 */
fun main(args: Array<String>) {
    val options = ExperimentOptions.parse(args.toList())
    val paths = options.paths
    val queries = SearchQuerySetParser.parse(paths.queriesFile.readText(Charsets.UTF_8))
    val modelFile = File(paths.modelDir, MODEL_FILE_NAME)
    checkPinnedModel(modelFile)
    val tokenizer = E5TokenizerLoader.fromModelDir(paths.modelDir)
    val results =
        OrtJvmEncoderSession.open(modelFile).use { session ->
            val env =
                ExperimentEnvironment(
                    { version -> readRows(csvOf(paths, version)) },
                    { version -> Sha256.hex(Sha256.ofFile(csvOf(paths, version))) },
                    tokenizer::encode,
                    SequenceEmbedder(session),
                    EmbeddingCache(paths.cacheDir)
                )
            PreprocessingExperimentRunner(env, queries, options.settings, ::println)
                .run(options.variants, options.versions)
        }
    val report = PreprocessingExperimentReport.format(results, options.settings, queries.size)
    println(report)
    paths.reportDir.mkdirs()
    File(paths.reportDir, "preprocessing-experiments.md").writeText(report, Charsets.UTF_8)
    val perVariant = File(paths.reportDir, "preprocessing")
    perVariant.mkdirs()
    for (result in results) {
        val text = SearchEvalReport.format(result.results, options.settings, queries.size)
        File(perVariant, "${result.variant.id}.md").writeText(text, Charsets.UTF_8)
    }
}

private fun csvOf(paths: ExperimentPaths, version: String): File {
    val csv = File(paths.bibleDir, "$version.csv")
    check(csv.isFile) { "Bible file not found: ${csv.path}" }
    return csv
}

private fun readRows(csv: File) =
    BibleCsvReader(FileInputStream(csv), csv.path).use { it.rows().toList() }
