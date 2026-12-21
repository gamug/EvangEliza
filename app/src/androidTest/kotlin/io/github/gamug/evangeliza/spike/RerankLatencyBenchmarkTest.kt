package io.github.gamug.evangeliza.spike

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.gamug.evangeliza.core.tokenizer.E5Tokenizer
import io.github.gamug.evangeliza.core.tokenizer.queryInput
import java.io.File
import java.util.Locale
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Everything loaded before the rerank measurements; the embedder is null unless asked for. */
private class RerankLoaded(
    val tokenizer: E5Tokenizer,
    val session: CrossEncoderSession,
    val embedder: BenchEmbedder?,
    val reranker: Reranker
)

/** One rerank call and the time of the query embedding that precedes it in the app. */
private class RerankRow(val sample: RerankSample, val embedNs: Long)

/**
 * Rerank spike: latency and memory of a cross-encoder over the first candidates of a query. Skipped
 * unless `-e rerank true`. It fails on preconditions and correctness only, never on latency. See
 * docs/ENVIRONMENT.md, section "Search latency benchmark (RSK-001)". It logs query indices, never text.
 */
@RunWith(AndroidJUnit4::class)
class RerankLatencyBenchmarkTest {
    private val arguments = InstrumentationRegistry.getArguments()
    private val args = BenchmarkArguments(arguments)
    private val rerankArgs = RerankArguments(arguments)
    private val report = BenchmarkReport()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun measuresRerankLatencyAndMemory() {
        assumeTrue("rerank is not true; benchmark skipped", rerankArgs.enabled)
        val rerankFile = File(rerankArgs.rerankDir, RerankArguments.MODEL_FILE)
        val embedderFile = File(args.modelDir, args.model.modelFile)
        val inputs = checkInputs(rerankFile, embedderFile)
        BenchmarkSetup.describe(context, args, inputs.sha256, report)
        val passages =
            BibleAsset.passages(context, rerankArgs.candidates.max(), rerankArgs.passageStride)
        describeRerank(passages.size)
        val ballast = MemoryBallast(context)
        val sampler = MemorySampler()
        var loaded: RerankLoaded? = null
        try {
            BenchmarkSteps.applyBallast(ballast, args, report)
            sampler.start()
            val ready = load(rerankFile, embedderFile, passages)
            loaded = ready
            runCold(ready, inputs.queries[0])
            rerankArgs.candidates.forEach { count ->
                reportCandidates(count, runCandidates(ready, inputs.queries, count))
            }
            sampler.stop()
            BenchmarkSteps.reportMemory(context, sampler, report)
            BenchmarkSteps.reportHash("rerank.modelSha256", rerankFile, report)
            if (rerankArgs.alsoLoadEmbedder) {
                BenchmarkSteps.reportHash("modelSha256", embedderFile, report)
            }
            report.complete()
        } finally {
            sampler.stop()
            loaded?.session?.close()
            loaded?.embedder?.close()
            ballast.release()
            report.send()
        }
    }

    private fun checkInputs(rerankFile: File, embedderFile: File): QueryInputs {
        val inputs =
            BenchmarkSetup.check(rerankFile, RerankArguments.MODEL_BYTES, File(args.tokenizerDir))
        if (rerankArgs.alsoLoadEmbedder) {
            BenchmarkSetup.requireModel(embedderFile, args.model.modelBytes)
        }
        return inputs
    }

    private fun describeRerank(passageCount: Int) {
        report.put("rerank.candidates", rerankArgs.candidates.joinToString(","))
        report.put("rerank.batch", rerankArgs.rerankBatch)
        report.put("rerank.maxLength", rerankArgs.rerankMaxLength)
        report.put("rerank.passageStride", rerankArgs.passageStride)
        report.put("rerank.passages", passageCount)
        report.put("rerank.alsoLoadEmbedder", rerankArgs.alsoLoadEmbedder)
        report.put("rerank.modelBytes", RerankArguments.MODEL_BYTES)
    }

    private fun load(rerankFile: File, embedderFile: File, passages: List<String>): RerankLoaded {
        val tokenizer = BenchmarkSteps.loadTokenizer(File(args.tokenizerDir), report)
        val embedder =
            if (rerankArgs.alsoLoadEmbedder) {
                val opened =
                    timed { BenchEmbedders.load(args.model, embedderFile, args.ortThreads) }
                report.put("modelLoadMs", formatMs(opened.ns / NS_PER_MS))
                opened.value
            } else {
                null
            }
        val session = timed { CrossEncoderSession.open(rerankFile, args.ortThreads) }
        report.put("rerank.modelLoadMs", formatMs(session.ns / NS_PER_MS))
        report.put("rerank.inputs", session.value.inputNames.sorted().joinToString("|"))
        val reranker =
            Reranker(
                tokenizer,
                session.value,
                passages,
                rerankArgs.rerankBatch,
                rerankArgs.rerankMaxLength
            )
        return RerankLoaded(tokenizer, session.value, embedder, reranker)
    }

    private fun runCold(loaded: RerankLoaded, query: String) {
        val count = rerankArgs.candidates.first()
        val row = step(loaded, query, count)
        report.put("rerank.coldFirstMs", formatMs(row.sample.totalNs / NS_PER_MS))
        report.put("rerank.coldFirstInferMs", formatMs(row.sample.inferNs / NS_PER_MS))
        report.put("rerank.coldFirstCandidates", count)
    }

    private fun runCandidates(
        loaded: RerankLoaded,
        queries: List<String>,
        count: Int
    ): List<RerankRow> {
        val rows = ArrayList<RerankRow>()
        for (round in 0 until args.rounds) {
            queries.forEachIndexed { index, query ->
                val row = step(loaded, query, count)
                rows.add(row)
                report.raw(rawLine(count, round, index, row))
            }
        }
        return rows
    }

    private fun step(loaded: RerankLoaded, query: String, count: Int): RerankRow {
        val embedNs =
            loaded.embedder?.let { embedder ->
                timed { embedder.embed(loaded.tokenizer.encode(queryInput(query))) }.ns
            } ?: 0L
        return RerankRow(loaded.reranker.rerank(query, count), embedNs)
    }

    private fun reportCandidates(count: Int, rows: List<RerankRow>) {
        val p = "rerank.c$count"
        val samples = rows.map { it.sample }
        report.put("$p.firstMs", formatMs(samples.first().totalNs / NS_PER_MS))
        report.putSummary("$p.warm", summary(samples.map { it.totalNs }.toLongArray()))
        report.putSummary("$p.warmTokenize", summary(samples.map { it.tokenizeNs }.toLongArray()))
        report.putSummary("$p.warmInfer", summary(samples.map { it.inferNs }.toLongArray()))
        if (rerankArgs.alsoLoadEmbedder) {
            report.putSummary("$p.embed", summary(rows.map { it.embedNs }.toLongArray()))
        }
        val pairs = samples.sumOf { it.candidates }
        val tokens = samples.sumOf { it.pairTokensSum }
        val mean = String.format(Locale.ROOT, "%.2f", tokens.toDouble() / pairs)
        report.put("$p.pairTokensMean", mean)
        report.put("$p.pairTokensMax", samples.maxOf { it.pairTokensMax })
        report.put("$p.pairs", pairs)
        report.put("$p.truncatedPairs", samples.sumOf { it.truncatedPairs })
    }

    private fun rawLine(count: Int, round: Int, index: Int, row: RerankRow): String {
        val s = row.sample
        return "phase=rerank,label=${args.runLabel},candidates=$count,round=$round," +
            "query=$index,pairTokensMax=${s.pairTokensMax},pairTokensSum=${s.pairTokensSum}," +
            "embedUs=${row.embedNs / NS_PER_US},tokenizeUs=${s.tokenizeNs / NS_PER_US}," +
            "inferUs=${s.inferNs / NS_PER_US},totalUs=${s.totalNs / NS_PER_US}"
    }

    private companion object {
        const val NS_PER_MS = 1_000_000.0
        const val NS_PER_US = 1_000L
    }
}
