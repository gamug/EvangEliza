package io.github.gamug.evangeliza.spike

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.gamug.evangeliza.core.search.BufferInt8Vectors
import io.github.gamug.evangeliza.core.search.HeapInt8Vectors
import io.github.gamug.evangeliza.core.search.Int8Vectors
import io.github.gamug.evangeliza.core.tokenizer.E5Tokenizer
import java.io.File
import java.nio.channels.FileChannel
import java.nio.file.StandardOpenOption
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Everything loaded in the cold phase. */
private class Loaded(
    val tokenizer: E5Tokenizer,
    val embedder: BenchEmbedder,
    val heap: Int8Vectors,
    val mmap: Int8Vectors,
    val reranker: Reranker?,
    val rerankSession: CrossEncoderSession?
)

/**
 * RSK-001 spike: end-to-end search latency and memory with the real model and synthetic vectors. Skipped
 * unless `-e rsk001 true`. It fails on preconditions and correctness only, never on latency. See
 * docs/ENVIRONMENT.md, section "Search latency benchmark (RSK-001)". It logs query indices, never text.
 */
@RunWith(AndroidJUnit4::class)
class SearchLatencyBenchmarkTest {
    private val arguments = InstrumentationRegistry.getArguments()
    private val args = BenchmarkArguments(arguments)
    private val rerankArgs = RerankArguments(arguments)
    private val report = BenchmarkReport()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun measuresSearchLatencyAndMemory() {
        assumeTrue("rsk001 is not true; benchmark skipped", args.enabled)
        val model = args.model
        val modelFile = File(args.modelDir, model.modelFile)
        val rerankFile = File(rerankArgs.rerankDir, RerankArguments.MODEL_FILE)
        val inputs = BenchmarkSetup.check(modelFile, model.modelBytes, File(args.tokenizerDir))
        if (args.sustainedRerank > 0) {
            BenchmarkSetup.requireModel(rerankFile, RerankArguments.MODEL_BYTES)
        }
        BenchmarkSetup.describe(context, args, inputs.sha256, report)
        val verses = BibleAsset.countVerses(context)
        report.put("verseCount", verses)
        report.put("dimension", model.dimension)
        report.put("seed", args.seed)
        val vectorsFile = File(context.cacheDir, "rsk001/synthetic-vectors.i8")
        val ballast = MemoryBallast(context)
        val sampler = MemorySampler()
        var loaded: Loaded? = null
        try {
            val scales = SyntheticVectors.write(vectorsFile, verses, model.dimension, args.seed)
            BenchmarkSteps.applyBallast(ballast, args, report)
            sampler.start()
            val ready = load(modelFile, vectorsFile, scales)
            loaded = ready
            measure(ready, inputs.queries)
            sampler.stop()
            BenchmarkSteps.reportMemory(context, sampler, report)
            BenchmarkSteps.reportHash("modelSha256", modelFile, report)
            if (args.sustainedRerank > 0) {
                BenchmarkSteps.reportHash("rerank.modelSha256", rerankFile, report)
            }
            report.complete()
        } finally {
            sampler.stop()
            loaded?.rerankSession?.close()
            loaded?.embedder?.close()
            ballast.release()
            vectorsFile.delete()
            report.send()
        }
    }

    private fun load(modelFile: File, vectorsFile: File, scales: FloatArray): Loaded {
        val dimension = args.model.dimension
        val tokenizer = BenchmarkSteps.loadTokenizer(File(args.tokenizerDir), report)
        val embedder = timed { BenchEmbedders.load(args.model, modelFile, args.ortThreads) }
        report.put("modelLoadMs", formatMs(embedder.ns / NS_PER_MS))
        report.put("model.inputs", embedder.value.inputNames.sorted().joinToString("|"))
        val heap = timed { HeapInt8Vectors(vectorsFile.readBytes(), scales, dimension) }
        report.put("heapVectorsLoadMs", formatMs(heap.ns / NS_PER_MS))
        val mmap =
            timed {
                val buffer =
                    FileChannel.open(vectorsFile.toPath(), StandardOpenOption.READ).use {
                        it.map(FileChannel.MapMode.READ_ONLY, 0, it.size())
                    }
                BufferInt8Vectors(buffer, scales, dimension)
            }
        report.put("mmapVectorsLoadMs", formatMs(mmap.ns / NS_PER_MS))
        val session = if (args.sustainedRerank > 0) openRerankSession() else null
        val reranker =
            session?.let {
                val passages =
                    BibleAsset.passages(context, args.sustainedRerank, rerankArgs.passageStride)
                Reranker(
                    tokenizer,
                    it,
                    passages,
                    rerankArgs.rerankBatch,
                    rerankArgs.rerankMaxLength
                )
            }
        return Loaded(tokenizer, embedder.value, heap.value, mmap.value, reranker, session)
    }

    private fun openRerankSession(): CrossEncoderSession {
        val file = File(rerankArgs.rerankDir, RerankArguments.MODEL_FILE)
        val session = timed { CrossEncoderSession.open(file, args.ortThreads) }
        report.put("rerank.modelLoadMs", formatMs(session.ns / NS_PER_MS))
        report.put("rerank.inputs", session.value.inputNames.sorted().joinToString("|"))
        return session.value
    }

    private fun measure(loaded: Loaded, queries: List<String>) {
        val pipeline =
            BenchmarkPipeline(loaded.tokenizer, loaded.embedder, loaded.heap, loaded.mmap)
        runCold(pipeline, queries)
        if (args.sustained > 0) {
            report.put("mode", "sustained")
            SustainedRun(context, args, report).run(pipeline, loaded.reranker, queries)
        } else {
            report.put("mode", "warm")
            reportSummaries(runWarm(pipeline, queries))
        }
    }

    private fun runCold(pipeline: BenchmarkPipeline, queries: List<String>) {
        val s = pipeline.run(queries[0], mmapFirst = false)
        assertTrue("Heap and memory-mapped hits differ on the cold query", s.hitsEqual)
        val p = "coldFirstQuery"
        report.put("$p.tokens", s.tokens)
        report.put("$p.tokenizeMs", formatMs(s.tokenizeNs / NS_PER_MS))
        report.put("$p.embedMs", formatMs(s.embedNs / NS_PER_MS))
        report.put("$p.quantizeMs", formatMs(s.quantizeNs / NS_PER_MS))
        report.put("$p.heapScanMs", formatMs(s.heapScanNs / NS_PER_MS))
        report.put("$p.heapTopKMs", formatMs(s.heapTopKNs / NS_PER_MS))
        report.put("$p.mmapScanMs", formatMs(s.mmapScanNs / NS_PER_MS))
        report.put("$p.mmapTopKMs", formatMs(s.mmapTopKNs / NS_PER_MS))
        report.put("$p.e2eHeapMs", formatMs(s.e2eHeapNs / NS_PER_MS))
        report.put("$p.e2eMmapMs", formatMs(s.e2eMmapNs / NS_PER_MS))
    }

    private fun runWarm(pipeline: BenchmarkPipeline, queries: List<String>): List<Sample> {
        val samples = ArrayList<Sample>()
        for (round in 0 until args.rounds) {
            queries.forEachIndexed { index, query ->
                val s = pipeline.run(query, mmapFirst = round % 2 == 1)
                assertTrue(
                    "Heap and memory-mapped hits differ (round $round, query $index)",
                    s.hitsEqual
                )
                samples.add(s)
                report.raw(rawLine(round, index, s))
            }
        }
        return samples
    }

    private fun rawLine(round: Int, index: Int, s: Sample): String {
        val us = { ns: Long -> ns / NS_PER_US }
        return "label=${args.runLabel},round=$round,query=$index,tokens=${s.tokens}," +
            "tokenizeUs=${us(s.tokenizeNs)},embedUs=${us(s.embedNs)}," +
            "quantizeUs=${us(s.quantizeNs)},heapScanUs=${us(s.heapScanNs)}," +
            "heapTopKUs=${us(s.heapTopKNs)},mmapScanUs=${us(s.mmapScanNs)}," +
            "mmapTopKUs=${us(s.mmapTopKNs)}"
    }

    private fun reportSummaries(samples: List<Sample>) {
        val metrics: Map<String, (Sample) -> Long> =
            linkedMapOf(
                "warm.tokenize" to { s -> s.tokenizeNs },
                "warm.embed" to { s -> s.embedNs },
                "warm.quantize" to { s -> s.quantizeNs },
                "warm.heapScan" to { s -> s.heapScanNs },
                "warm.heapTopK" to { s -> s.heapTopKNs },
                "warm.mmapScan" to { s -> s.mmapScanNs },
                "warm.mmapTopK" to { s -> s.mmapTopKNs },
                "warm.e2eHeap" to { s -> s.e2eHeapNs },
                "warm.e2eMmap" to { s -> s.e2eMmapNs }
            )
        val summaries = metrics.mapValues { (_, f) -> summary(samples.map(f).toLongArray()) }
        summaries.forEach { (name, s) -> report.putSummary(name, s) }
        report.put("targetMs", TARGET_MS)
        report.put("e2eHeapP95WithinTarget", summaries.getValue("warm.e2eHeap").p95 <= TARGET_MS)
        report.put("e2eMmapP95WithinTarget", summaries.getValue("warm.e2eMmap").p95 <= TARGET_MS)
    }

    private companion object {
        const val NS_PER_MS = 1_000_000.0
        const val NS_PER_US = 1_000L
        const val TARGET_MS = 2000
    }
}
