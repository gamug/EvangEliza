package io.github.gamug.evangeliza.core.tokenizer.parity

private const val WINDOW = 6

/** At most this many mismatches per source are described in the report; all are counted. */
private const val MAX_REPORTED = 10

internal const val REDACTED = "[redacted, licensed]"

/** The first difference between the oracle ids ([expectedWindow]) and the Kotlin ids ([actualWindow]). */
internal data class Mismatch(
    val label: String,
    val firstIndex: Int,
    val expectedSize: Int,
    val actualSize: Int,
    val expectedWindow: List<Int>,
    val actualWindow: List<Int>
)

/** The outcome for one source (a bible version or the queries). */
internal data class SourceResult(
    val name: String,
    val compared: Int,
    val mismatches: Int,
    val atMaxLength: Int,
    val first: List<Mismatch>
)

/** One compared row: its number in the oracle file, the label to print, the text and the encoder input. */
internal class ParityRow(val number: Int, val label: String, val text: String, val input: String)

/** Encodes the input of every row with [encode] and compares the ids with [expected]; no I/O. */
internal fun compareSource(
    name: String,
    rows: List<ParityRow>,
    expected: List<IntArray>,
    maxLength: Int,
    encode: (String) -> IntArray
): SourceResult {
    require(rows.size == expected.size) {
        "$name: ${rows.size} inputs and ${expected.size} expected lines differ in number"
    }
    var mismatches = 0
    var atMax = 0
    val first = ArrayList<Mismatch>()
    for ((index, row) in rows.withIndex()) {
        if (expected[index].size == maxLength) atMax++
        val actual = encode(row.input)
        if (!actual.contentEquals(expected[index])) {
            mismatches++
            if (first.size < MAX_REPORTED) first.add(describe(row.label, expected[index], actual))
        }
    }
    return SourceResult(name, rows.size, mismatches, atMax, first)
}

private fun describe(label: String, expected: IntArray, actual: IntArray): Mismatch {
    val common = minOf(expected.size, actual.size)
    val index = (0 until common).firstOrNull { expected[it] != actual[it] } ?: common
    return Mismatch(
        label,
        index,
        expected.size,
        actual.size,
        window(expected, index),
        window(actual, index)
    )
}

private fun window(ids: IntArray, center: Int): List<Int> =
    ids.slice(maxOf(0, center - WINDOW)..minOf(ids.size - 1, center + WINDOW))

/**
 * The parity report: the [header] lines, one block per source, then the last line `Verdict: PASS` (no
 * mismatch) or `Verdict: FAIL`. Id windows of the sources in [redactWindowsFor] print as [REDACTED].
 */
internal fun formatReport(
    header: List<String>,
    results: List<SourceResult>,
    redactWindowsFor: Set<String> = emptySet()
): String {
    val lines = ArrayList<String>(header)
    for (result in results) {
        lines.add(
            "${result.name}: compared ${result.compared}, mismatches ${result.mismatches}, " +
                "at max_length ${result.atMaxLength}"
        )
        for (mismatch in result.first) {
            lines.addAll(mismatchLines(mismatch, result.name in redactWindowsFor))
        }
    }
    val total = results.sumOf { it.mismatches }
    lines.add(if (total == 0) "Verdict: PASS" else "Verdict: FAIL")
    return lines.joinToString("\n", postfix = "\n")
}

private fun mismatchLines(mismatch: Mismatch, redact: Boolean): List<String> {
    val expected = if (redact) REDACTED else mismatch.expectedWindow.toString()
    val actual = if (redact) REDACTED else mismatch.actualWindow.toString()
    return listOf(
        "MISMATCH ${mismatch.label}: first difference at index ${mismatch.firstIndex} " +
            "(expected ${mismatch.expectedSize} ids, actual ${mismatch.actualSize})",
        "  expected: $expected",
        "  actual:   $actual"
    )
}
