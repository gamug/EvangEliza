package io.github.gamug.evangeliza.indexbuilder

import java.util.Locale

private const val PERCENT = 100.0
private const val ZERO = "0.0"
private const val NEGATIVE_ZERO = "-0.0"

/** Writes the Markdown comparison of preprocessing variants. Ids, counts and percentages only: no text. */
object PreprocessingExperimentReport {
    fun format(results: List<VariantResult>, settings: EvalSettings, queryCount: Int): String {
        val out = StringBuilder()
        out.appendLine("# Preprocessing experiments (TASK-091)")
        out.appendLine()
        out.appendLine(
            "Experimental only: built under index-builder/build/experiments, never uploaded or " +
                "shipped; production preprocessing is version 1 (adr-019)."
        )
        out.appendLine()
        out.appendLine(
            "Top $EVAL_TOP_K. Settings: rrfK=${settings.rrfK}, " +
                "exactRanks=${settings.exactRanks}, semanticTopN=${settings.semanticTopN}, " +
                "exactLimit=${settings.exactLimit}. Queries: $queryCount."
        )
        out.appendLine()
        recipes(out, results)
        scores(out, results)
        return out.toString()
    }

    private fun recipes(out: StringBuilder, results: List<VariantResult>) {
        out.appendLine("| Variant | Passage input | Query input | Scoring |")
        out.appendLine("| --- | --- | --- | --- |")
        for (result in results) {
            val v = result.variant
            val cells =
                listOf(v.id, v.passage.description, v.query.description, v.scoring.description)
            out.appendLine(cells.joinToString(" | ", "| ", " |"))
        }
        out.appendLine()
    }

    private fun scores(out: StringBuilder, results: List<VariantResult>) {
        val baseline =
            results.firstOrNull { it.variant == PreprocessingVariant.V1 }
                ?.results.orEmpty().associateBy { it.version }
        out.appendLine(
            "| Variant | Version | Scored | Semantic top-5 | Hybrid top-5 | " +
                "Semantic vs v1 | Hybrid vs v1 |"
        )
        out.appendLine("| --- | --- | --- | --- | --- | --- | --- |")
        for (result in results) {
            for (version in result.results) {
                val base = baseline[version.version]
                val cells =
                    listOf(
                        result.variant.id,
                        version.version,
                        version.mode(EvalMode.SEMANTIC).scored,
                        percent(version.mode(EvalMode.SEMANTIC)),
                        percent(version.mode(EvalMode.HYBRID)),
                        delta(version, base, EvalMode.SEMANTIC),
                        delta(version, base, EvalMode.HYBRID)
                    )
                out.appendLine(cells.joinToString(" | ", "| ", " |"))
            }
        }
    }

    private fun rate(mode: ModeResult): Double = PERCENT * mode.hits / mode.scored

    private fun percent(mode: ModeResult): String = if (mode.scored == 0) {
        "n/a"
    } else {
        String.format(Locale.ROOT, "%.1f%%", rate(mode))
    }

    private fun delta(version: VersionResult, base: VersionResult?, mode: EvalMode): String {
        val now = version.mode(mode)
        val before = base?.mode(mode)
        val comparable = before != null && before.scored > 0 && now.scored > 0
        if (!comparable) return "n/a"
        val diff = rate(now) - rate(requireNotNull(before))
        val text = String.format(Locale.ROOT, "%.1f", diff)
        val rounded = if (text == NEGATIVE_ZERO) ZERO else text
        val sign = if (diff > 0 && rounded != ZERO) "+" else ""
        return "$sign$rounded pp"
    }
}
