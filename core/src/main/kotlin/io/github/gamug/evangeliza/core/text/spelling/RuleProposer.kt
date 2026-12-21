package io.github.gamug.evangeliza.core.text.spelling

/** The most rewrite steps that one proposal may use. */
const val MAX_RULE_STEPS = 2

private const val MAX_ALTERNATIVES = 2

/** Proposes the modern form of a variant by applying [rules] up to [MAX_RULE_STEPS] times (class A). */
class RuleProposer(
    private val modernCounts: Map<String, Int>,
    private val rules: List<RewriteRule> = SpellingRules.ALL
) {
    private class Hit(val form: String, val labels: List<String>)

    /** The best attested form, or null. The winner has the most uses in the modern version, then the fewest steps. */
    fun propose(variant: String): Proposal? {
        val ranked =
            search(variant).sortedWith(
                compareByDescending<Hit> { modernCounts.getValue(it.form) }
                    .thenBy { it.labels.size }
                    .thenBy { it.form }
            )
        val best = ranked.firstOrNull() ?: return null
        val alternatives = ranked.drop(1).take(MAX_ALTERNATIVES).map { it.form }
        return Proposal(best.form, best.labels.joinToString("+"), alternatives)
    }

    private fun search(variant: String): List<Hit> {
        val seen = hashSetOf(variant)
        var frontier = listOf(Hit(variant, emptyList()))
        val hits = ArrayList<Hit>()
        repeat(MAX_RULE_STEPS) {
            frontier = frontier.flatMap { expand(it, seen) }
            hits.addAll(frontier.filter { it.form in modernCounts })
        }
        return hits
    }

    private fun expand(hit: Hit, seen: MutableSet<String>): List<Hit> = rules.flatMap { rule ->
        rule.rewrites(hit.form).filter { seen.add(it) }.map { Hit(it, hit.labels + rule.label) }
    }
}
