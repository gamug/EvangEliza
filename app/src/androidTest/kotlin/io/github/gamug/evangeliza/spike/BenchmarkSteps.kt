package io.github.gamug.evangeliza.spike

import android.content.Context
import io.github.gamug.evangeliza.core.tokenizer.E5Tokenizer
import io.github.gamug.evangeliza.core.tokenizer.E5TokenizerLoader
import java.io.File

private const val NS_PER_MS = 1_000_000.0
private const val XLMR_VOCAB = 250_002

/** Steps shared by the search and rerank benchmarks. */
object BenchmarkSteps {
    /** Fills memory until the target is reached, when the arguments ask for it. */
    fun applyBallast(ballast: MemoryBallast, args: BenchmarkArguments, report: BenchmarkReport) {
        if (args.ballastTargetAvailMb <= 0) return
        val result = ballast.apply(args.ballastTargetAvailMb, args.ballastMaxMb)
        report.put("ballastTargetAvailMb", args.ballastTargetAvailMb)
        report.put("ballastMb", result.ballastMb)
        report.put("availMemAfterBallastMb", result.availMemAfterMb)
        report.put("ballastStopReason", result.stopReason)
    }

    /** Puts the memory figures at the end of the run into [report]. */
    fun reportMemory(context: Context, sampler: MemorySampler, report: BenchmarkReport) {
        BenchmarkSetup.describeEnd(context, report)
        report.put("peakRssMb", sampler.peakRssMb)
        report.put("peakJavaHeapMb", sampler.peakJavaHeapMb)
        report.put("peakNativeHeapMb", sampler.peakNativeHeapMb)
    }

    /**
     * Loads the tokenizer from [dir], by default the folder of the chosen profile. The reranker
     * reuses it, so its ids are a stand-in; the XLM-R vocabulary must not be larger than theirs.
     */
    fun loadTokenizer(dir: File, report: BenchmarkReport): E5Tokenizer {
        val tokenizer = timed { E5TokenizerLoader.fromModelDir(dir) }
        report.put("tokenizerLoadMs", formatMs(tokenizer.ns / NS_PER_MS))
        report.put("tokenizer.vocabSize", tokenizer.value.vocabSize)
        check(tokenizer.value.vocabSize <= XLMR_VOCAB) {
            "Tokenizer vocabulary ${tokenizer.value.vocabSize} is larger than $XLMR_VOCAB"
        }
        return tokenizer.value
    }

    /** Puts the SHA-256 of [file] under [key]; call it after the measurement. */
    fun reportHash(key: String, file: File, report: BenchmarkReport) {
        report.put(key, FileHashes.sha256(file))
    }
}
