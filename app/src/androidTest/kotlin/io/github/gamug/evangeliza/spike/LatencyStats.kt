package io.github.gamug.evangeliza.spike

import java.util.Locale
import kotlin.math.ceil

private const val NS_PER_MS = 1_000_000.0
private const val RANK_EPSILON = 1e-9

/** Latency summary in milliseconds. */
data class Summary(val p50: Double, val p95: Double, val max: Double, val mean: Double, val n: Int)

/** Result of [timed]: the value and the elapsed nanoseconds. */
class Timed<T>(val value: T, val ns: Long)

/** Runs [block] and measures it with [System.nanoTime]. */
inline fun <T> timed(block: () -> T): Timed<T> {
    val start = System.nanoTime()
    val value = block()
    return Timed(value, System.nanoTime() - start)
}

/** Nearest-rank percentile: the value at index ceil(q * n) - 1 of [sortedNs]. */
fun nearestRank(sortedNs: LongArray, q: Double): Long {
    require(sortedNs.isNotEmpty()) { "no samples" }
    require(q in 0.0..1.0) { "q must be in [0, 1]" }
    val rank = ceil(q * sortedNs.size - RANK_EPSILON).toInt().coerceIn(1, sortedNs.size)
    return sortedNs[rank - 1]
}

/** Summary of [ns] (any order) in milliseconds. */
fun summary(ns: LongArray): Summary {
    val sorted = ns.sortedArray()
    return Summary(
        p50 = sorted.let { nearestRank(it, 0.50) } / NS_PER_MS,
        p95 = nearestRank(sorted, 0.95) / NS_PER_MS,
        max = sorted.last() / NS_PER_MS,
        mean = sorted.average() / NS_PER_MS,
        n = sorted.size
    )
}

/** Summary of the [count] samples of [ns] that start at [from]. */
fun windowSummary(ns: LongArray, from: Int, count: Int): Summary {
    require(from >= 0 && count >= 1 && from + count <= ns.size) {
        "window $from+$count is outside ${ns.size} samples"
    }
    return summary(ns.copyOfRange(from, from + count))
}

/** How much slower the last window is than the first: [lastMs] / [firstMs]. */
fun driftRatio(firstMs: Double, lastMs: Double): Double {
    require(firstMs > 0.0) { "firstMs must be positive" }
    return lastMs / firstMs
}

/** Milliseconds with three decimals, independent of the device locale. */
fun formatMs(ms: Double): String = String.format(Locale.ROOT, "%.3f", ms)
