package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.embedding.SequenceEmbedder
import io.github.gamug.evangeliza.core.tokenizer.E5TokenizerLoader
import java.io.File
import kotlin.system.exitProcess

/**
 * Entry point of `:index-builder:evaluateSearch`. Needs the real model, the Bible CSV files and the built indexes, so
 * the gate never runs it. Setup errors propagate and end the run with a nonzero exit code.
 */
fun main(args: Array<String>) {
    val options = EvalOptions.parse(args.toList())
    val paths = options.paths
    val queries = SearchQuerySetParser.parse(paths.queriesFile.readText(Charsets.UTF_8))
    val modelFile = File(paths.modelDir, MODEL_FILE_NAME)
    checkPinnedModel(modelFile)
    val tokenizer = E5TokenizerLoader.fromModelDir(paths.modelDir)
    val evaluator = SearchEvaluator(queries, options.settings)
    val results =
        OrtJvmEncoderSession.open(modelFile).use { session ->
            val loader = EvalCorpusLoader(paths, tokenizer::encode, SequenceEmbedder(session))
            options.versions.map { evaluator.evaluate(loader.load(it)) }
        }
    val report = SearchEvalReport.format(results, options.settings, queries.size)
    println(report)
    paths.reportFile.parentFile.mkdirs()
    paths.reportFile.writeText(report, Charsets.UTF_8)
    if (options.failOnMiss && !allPassed(results, HEADLINE_MODE)) exitProcess(1)
}
