package io.github.gamug.evangeliza.core.text.spelling

const val RV_1858 = "rv_1858"
const val RV_1909 = "rv_1909"
const val RVG_2004 = "rvg_2004"

/** Lists the old-spelling candidates of rv_1858 and rv_1909 against the vocabulary of [modernVersion] (WI-022). */
class CandidateFinder(private val modernVersion: String = RVG_2004) {
    private class Context(
        val modern: Vocabulary,
        val rv1858: Vocabulary,
        val rv1909: Vocabulary,
        val proposer: RuleProposer,
        val nearest: NearestModernWord
    )

    /** Every candidate, sorted by class A, B, C, then by total uses (most first), then by form. */
    fun find(vocabularies: Map<String, Vocabulary>): List<Candidate> {
        val modern = pick(vocabularies, modernVersion)
        val rv1858 = pick(vocabularies, RV_1858)
        val rv1909 = pick(vocabularies, RV_1909)
        val context =
            Context(
                modern,
                rv1858,
                rv1909,
                RuleProposer(modern.counts),
                NearestModernWord(modern.counts)
            )
        return (rv1858.counts.keys + rv1909.counts.keys)
            .filter { it !in modern.counts && !it.all { c -> c.isDigit() } }
            .map { candidate(it, context) }
            .sortedWith(
                compareBy<Candidate> {
                    it.confidence
                }.thenByDescending { it.total }.thenBy { it.variant }
            )
    }

    /** The joined forms of rv_1858 and rv_1909, most used first. */
    fun joinedForms(vocabularies: Map<String, Vocabulary>): List<JoinedForm> {
        val modern = pick(vocabularies, modernVersion)
        val joined1858 = pick(vocabularies, RV_1858).joined
        val joined1909 = pick(vocabularies, RV_1909).joined
        return (joined1858.keys + joined1909.keys)
            .map {
                val concatenated = it.replace("-", "")
                JoinedForm(
                    it,
                    joined1858[it] ?: 0,
                    joined1909[it] ?: 0,
                    concatenated,
                    concatenated in modern.counts
                )
            }
            .sortedWith(
                compareByDescending<JoinedForm> {
                    it.count1858 + it.count1909
                }.thenBy { it.joined }
            )
    }

    private fun pick(vocabularies: Map<String, Vocabulary>, version: String): Vocabulary =
        requireNotNull(vocabularies[version]) { "Missing vocabulary: $version" }

    private fun candidate(variant: String, c: Context): Candidate {
        val stat1858 = stat(c.rv1858, variant)
        val stat1909 = stat(c.rv1909, variant)
        val ruled = c.proposer.propose(variant)
        val proposal = ruled ?: c.nearest.find(variant, stat1858.count + stat1909.count)
        val confidence =
            when {
                ruled != null -> Confidence.A
                proposal != null -> Confidence.B
                else -> Confidence.C
            }
        val counts =
            proposal?.let {
                ModernCounts(
                    c.rv1858.counts[it.modern] ?: 0,
                    c.rv1909.counts[it.modern] ?: 0,
                    c.modern.counts.getValue(it.modern)
                )
            }
        return Candidate(
            variant,
            confidence,
            proposal?.modern,
            proposal?.rule,
            proposal?.alternatives.orEmpty(),
            stat1858,
            stat1909,
            counts
        )
    }

    private fun stat(vocabulary: Vocabulary, variant: String): VariantStat =
        VariantStat(vocabulary.counts[variant] ?: 0, vocabulary.capitalized[variant] ?: 0)
}
