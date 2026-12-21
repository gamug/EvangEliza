package io.github.gamug.evangeliza.core.text.spelling

import kotlin.math.abs

/** Damerau-Levenshtein distance (adjacent swaps count as one edit), bounded. */
object EditDistance {
    /** The distance between [a] and [b], or `limit + 1` when it is greater than [limit]. */
    fun bounded(a: String, b: String, limit: Int): Int {
        if (abs(a.length - b.length) > limit) return limit + 1
        var beforePrevious = IntArray(b.length + 1)
        var previous = IntArray(b.length + 1) { it }
        var current = IntArray(b.length + 1)
        for (i in 1..a.length) {
            current[0] = i
            for (j in 1..b.length) {
                val substitution = if (a[i - 1] == b[j - 1]) 0 else 1
                var d = minOf(previous[j] + 1, current[j - 1] + 1, previous[j - 1] + substitution)
                if (isSwap(a, b, i, j)) {
                    d = minOf(d, beforePrevious[j - 2] + 1)
                }
                current[j] = d
            }
            val reused = beforePrevious
            beforePrevious = previous
            previous = current
            current = reused
        }
        return minOf(previous[b.length], limit + 1)
    }

    /** True if the last two characters of the prefixes of length [i] and [j] are the same two, swapped. */
    private fun isSwap(a: String, b: String, i: Int, j: Int): Boolean =
        i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]
}
