package io.github.gamug.evangeliza.spike

import android.content.Context
import org.junit.Assert.assertTrue

private const val NS_PER_MS = 1_000_000.0
private const val NS_PER_US = 1_000L
private const val THERMAL_EVERY = 10

/** Scenario H: many queries back to back, to see throttling as a drift between first and last. */
class SustainedRun(
    private val context: Context,
    private val args: BenchmarkArguments,
    private val report: BenchmarkReport
) {
    /** Runs the sustained queries back to back; with a [reranker], each one also reranks. */
    fun run(pipeline: BenchmarkPipeline, reranker: Reranker?, queries: List<String>) {
        val n = args.sustained
        val thermalStart = BenchmarkSetup.thermalStatus(context)
        val batteryStart = BenchmarkSetup.batteryPercent(context)
        report.put("sustained.n", n)
        report.put("sustained.window", args.sustainedWindow)
        report.put("sustained.rerankCandidates", if (reranker == null) 0 else args.sustainedRerank)
        report.put("sustained.thermalStatusStart", thermalStart)
        report.put("sustained.batteryPctStart", batteryStart)
        val search = LongArray(n)
        val embed = LongArray(n)
        val e2e = LongArray(n)
        val rerank = LongArray(n)
        var thermalMax = thermalStart
        val start = System.nanoTime()
        for (i in 0 until n) {
            val q = i % queries.size
            val s = pipeline.run(queries[q], mmapFirst = false)
            assertTrue("Hits differ (sustained $i, query $q)", s.hitsEqual)
            val r = reranker?.rerank(queries[q], args.sustainedRerank)
            embed[i] = s.embedNs
            e2e[i] = s.e2eMmapNs
            rerank[i] = r?.totalNs ?: 0L
            search[i] = e2e[i] + rerank[i]
            report.raw(rawLine(i, q, s, rerank[i]))
            if (i % THERMAL_EVERY == 0) {
                thermalMax = maxOf(thermalMax, BenchmarkSetup.thermalStatus(context))
            }
        }
        val wallNs = System.nanoTime() - start
        report.put("sustained.wallMs", formatMs(wallNs / NS_PER_MS))
        report.put("sustained.thermalStatusEnd", BenchmarkSetup.thermalStatus(context))
        report.put("sustained.thermalStatusMax", thermalMax)
        report.put("sustained.batteryPctEnd", BenchmarkSetup.batteryPercent(context))
        reportWindows("search", search)
        reportWindows("embed", embed)
        reportWindows("e2eMmap", e2e)
        if (reranker != null) reportWindows("rerank", rerank)
    }

    private fun reportWindows(name: String, ns: LongArray) {
        val window = args.sustainedWindow
        report.putSummary("sustained.$name", summary(ns))
        val first = windowSummary(ns, 0, window)
        val last = windowSummary(ns, ns.size - window, window)
        report.put("sustained.first.$name.p95Ms", formatMs(first.p95))
        report.put("sustained.last.$name.p95Ms", formatMs(last.p95))
        report.put("sustained.$name.p95DriftRatio", formatMs(driftRatio(first.p95, last.p95)))
    }

    private fun rawLine(i: Int, query: Int, s: Sample, rerankNs: Long): String =
        "phase=sustained,label=${args.runLabel},i=$i,query=$query,tokens=${s.tokens}," +
            "embedUs=${s.embedNs / NS_PER_US},e2eMmapUs=${s.e2eMmapNs / NS_PER_US}," +
            "rerankUs=${rerankNs / NS_PER_US}"
}
