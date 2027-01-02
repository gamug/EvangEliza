package io.github.gamug.evangeliza.data.graph

import io.github.gamug.evangeliza.domain.graph.GraphStore
import kotlin.math.abs

/** The float tolerance of the comparison. The store and Python read the same IEEE doubles, so 1e-9 is slack. */
internal const val FLOAT_TOLERANCE = 1e-9

/** What a replay of all the recorded calls found. */
internal class ParityReport(
    val compared: Map<Int, String>,
    val skipped: Map<Int, SkipReason>,
    val dropped: Map<Int, Int>,
    val reworded: Map<Int, Int>,
    val failures: List<String>
)

/** Replays each recorded call on the store and compares the result with the record, in ids. */
internal class ParityRunner(store: GraphStore, private val ids: ParityIds) {
    private val handlers: Map<String, ParityHandler> =
        ClaimHandlers(store, ids).byMethod + NodeHandlers(store, ids).byMethod +
            PlaceHandlers(store, ids).byMethod

    /** The methods that have a handler: the 20 methods of P's store. */
    fun methods(): Set<String> = handlers.keys

    fun replay(cases: List<ParityCase>): ParityReport {
        val compared = LinkedHashMap<Int, String>()
        val skipped = LinkedHashMap<Int, SkipReason>()
        val dropped = LinkedHashMap<Int, Int>()
        val reworded = LinkedHashMap<Int, Int>()
        val failures = ArrayList<String>()
        for (case in cases) {
            val handler = handlers[case.method]
            if (handler == null) {
                failures += "#${case.index} ${case.method}: no handler"
                continue
            }
            try {
                val outcome = handler(ParityArgs(case.args, ids), case.result)
                compared[case.index] = case.method
                if (outcome.dropped > 0) dropped[case.index] = outcome.dropped
                if (outcome.reworded > 0) reworded[case.index] = outcome.reworded
                difference(outcome.actual, outcome.expected)?.let {
                    failures += "#${case.index} ${case.method}: $it"
                }
            } catch (skip: SkipCase) {
                skipped[case.index] = skip.reason
            }
        }
        return ParityReport(compared, skipped, dropped, reworded, failures)
    }

    companion object {
        /** A description of the first difference between two plain values, or null when they are equal. */
        fun difference(actual: Any?, expected: Any?): String? = when {
            actual is Map<*, *> && expected is Map<*, *> -> mapDifference(actual, expected)
            actual is List<*> && expected is List<*> -> listDifference(actual, expected)
            actual is Number && expected is Number -> numberDifference(actual, expected)
            actual == expected -> null
            else -> "${show(actual)} is not ${show(expected)}"
        }

        private fun mapDifference(actual: Map<*, *>, expected: Map<*, *>): String? =
            if (actual.keys != expected.keys) {
                "keys ${actual.keys} are not ${expected.keys}"
            } else {
                actual.keys.firstNotNullOfOrNull { key ->
                    difference(actual[key], expected[key])?.let { "$key: $it" }
                }
            }

        private fun listDifference(actual: List<*>, expected: List<*>): String? =
            if (actual.size != expected.size) {
                "${actual.size} rows are not ${expected.size} rows: ${show(
                    actual
                )} / ${show(expected)}"
            } else {
                actual.indices.firstNotNullOfOrNull { i ->
                    difference(actual[i], expected[i])?.let { "[$i] $it" }
                }
            }

        private fun numberDifference(actual: Number, expected: Number): String? {
            val same =
                if (actual is Double || expected is Double) {
                    abs(actual.toDouble() - expected.toDouble()) <= FLOAT_TOLERANCE
                } else {
                    actual.toLong() == expected.toLong()
                }
            return if (same) null else "$actual is not $expected"
        }

        private fun show(value: Any?): String = value.toString().take(MAX_SHOWN)

        private const val MAX_SHOWN = 300
    }
}
