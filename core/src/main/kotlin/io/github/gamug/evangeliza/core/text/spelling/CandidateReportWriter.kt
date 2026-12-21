package io.github.gamug.evangeliza.core.text.spelling

private val REVIEW_HEADER =
    listOf(
        "decision", "variant", "modern", "class", "rule", "count_1858", "count_1909",
        "modern_count_1858", "modern_count_1909", "modern_count_rvg2004", "cap_pct", "alternatives"
    )
private val JOINS_HEADER =
    listOf("joined_form", "count_1858", "count_1909", "concatenated", "concatenated_in_rvg2004")

/**
 * Writes the candidate reports (WI-022): UTF-8 text with LF line ends. They hold word forms and counts only, never
 * verse text, and still stay in a git-ignored folder because the forms come from licensed text.
 */
object CandidateReportWriter {
    /** The review table: one row per candidate, with a blank decision column for the reviewer. */
    fun writeReview(candidates: List<Candidate>, out: Appendable) {
        writeRow(REVIEW_HEADER, out)
        for (c in candidates) {
            val counts = c.modernCounts
            writeRow(
                listOf(
                    "",
                    c.variant,
                    c.modern.orEmpty(),
                    c.confidence.name,
                    c.rule.orEmpty(),
                    c.rv1858.count.toString(),
                    c.rv1909.count.toString(),
                    counts?.rv1858?.toString().orEmpty(),
                    counts?.rv1909?.toString().orEmpty(),
                    counts?.rvg2004?.toString().orEmpty(),
                    c.capitalizedPercent.toString(),
                    c.alternatives.joinToString(",")
                ),
                out
            )
        }
    }

    /** The counts of candidates per version, per class and per rule. */
    fun writeSummary(candidates: List<Candidate>, out: Appendable) {
        out.append("# Old-spelling candidates\n\n## Candidates per version\n\n")
        out.append("- $RV_1858: ${candidates.count { it.rv1858.count > 0 }}\n")
        out.append("- $RV_1909: ${candidates.count { it.rv1909.count > 0 }}\n")
        out.append("- both: ${candidates.size}\n\n## Candidates per class\n\n")
        for (confidence in Confidence.entries) {
            out.append(
                "- ${confidence.name}: ${candidates.count {
                    it.confidence == confidence
                }}\n"
            )
        }
        out.append("\n## Candidates per rule\n\n")
        val perRule = candidates.mapNotNull { it.rule }.groupingBy { it }.eachCount()
        for ((rule, count) in perRule.entries.sortedWith(
            compareByDescending<Map.Entry<String, Int>> {
                it.value
            }.thenBy { it.key }
        )) {
            out.append("- $rule: $count\n")
        }
    }

    /** The joined forms, which the normalizer splits into several words. */
    fun writeJoins(joins: List<JoinedForm>, out: Appendable) {
        writeRow(JOINS_HEADER, out)
        for (j in joins) {
            writeRow(
                listOf(
                    j.joined,
                    j.count1858.toString(),
                    j.count1909.toString(),
                    j.concatenated,
                    j.concatenatedInModern.toString()
                ),
                out
            )
        }
    }

    private fun writeRow(fields: List<String>, out: Appendable) {
        out.append(fields.joinToString("\t")).append('\n')
    }
}
