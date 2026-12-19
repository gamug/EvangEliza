package io.github.gamug.evangeliza.indexbuilder

import io.github.gamug.evangeliza.core.bible.VerseId
import java.util.Locale

private const val PERCENT = 100.0

/** Writes the Markdown report of a search evaluation. Counts, verse ids and query strings only: never verse text. */
object SearchEvalReport {
    fun format(results: List<VersionResult>, settings: EvalSettings, queryCount: Int): String {
        val out = StringBuilder()
        out.appendLine("# Search evaluation (AC-FR013-02)")
        out.appendLine()
        out.appendLine(
            "Top $EVAL_TOP_K, pass threshold 100%. Headline mode: ${name(HEADLINE_MODE)}."
        )
        out.appendLine()
        out.appendLine(
            "Settings: rrfK=${settings.rrfK}, exactRanks=${settings.exactRanks}, " +
                "semanticTopN=${settings.semanticTopN}, exactLimit=${settings.exactLimit}. " +
                "Queries: $queryCount."
        )
        out.appendLine()
        table(out, results)
        results.forEach { version(out, it) }
        verdict(out, results)
        return out.toString()
    }

    private fun table(out: StringBuilder, results: List<VersionResult>) {
        out.appendLine("| Version | Mode | Scored | Hits | Hit rate |")
        out.appendLine("| --- | --- | --- | --- | --- |")
        for (result in results) {
            for (mode in result.modes) {
                val cells =
                    listOf(result.version, name(mode.mode), mode.scored, mode.hits, percent(mode))
                out.appendLine(cells.joinToString(" | ", "| ", " |"))
            }
        }
        out.appendLine()
    }

    private fun version(out: StringBuilder, result: VersionResult) {
        out.appendLine("## ${result.version}")
        out.appendLine()
        val lines = result.unscored.joinToString(", ") { it.line.toString() }
        val suffix = if (result.unscored.isEmpty()) "" else " (lines $lines)"
        out.appendLine(
            "Not scored (no expected id in this version): ${result.unscored.size}$suffix"
        )
        out.appendLine()
        for (mode in result.modes) {
            out.appendLine("Misses (${name(mode.mode)}):")
            if (mode.misses.isEmpty()) out.appendLine("- none")
            mode.misses.forEach { out.appendLine("- ${missLine(it)}") }
            out.appendLine()
        }
    }

    private fun missLine(outcome: QueryOutcome): String {
        val top = if (outcome.top.isEmpty()) "(none)" else ids(outcome.top)
        return "line ${outcome.query.line} | ${outcome.query.query} | " +
            "expected ${ids(outcome.scoredIds)} | top $EVAL_TOP_K: $top"
    }

    private fun verdict(out: StringBuilder, results: List<VersionResult>) {
        out.appendLine("## Verdict")
        out.appendLine()
        for (mode in EvalMode.entries) {
            val label = if (mode == HEADLINE_MODE) "(AC-FR013-02)" else "(informational)"
            val state = if (allPassed(results, mode)) "PASS" else "FAIL"
            val rates = results.joinToString(", ") { "${it.version} ${percent(it.mode(mode))}" }
            out.appendLine("- ${name(mode)} $label: $state ($rates)")
        }
    }

    private fun name(mode: EvalMode): String = mode.name.lowercase(Locale.ROOT)

    private fun ids(list: List<VerseId>): String = list.joinToString(", ")

    private fun percent(mode: ModeResult): String = if (mode.scored == 0) {
        "n/a"
    } else {
        String.format(Locale.ROOT, "%.1f%%", PERCENT * mode.hits / mode.scored)
    }
}
