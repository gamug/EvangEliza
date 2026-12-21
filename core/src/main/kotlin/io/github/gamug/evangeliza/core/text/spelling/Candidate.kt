package io.github.gamug.evangeliza.core.text.spelling

private const val PERCENT = 100

/** How often a form is used in one version, and how often it starts with a capital letter. */
data class VariantStat(val count: Int, val capitalized: Int)

/** How often the proposed modern form is used in each version. */
data class ModernCounts(val rv1858: Int, val rv1909: Int, val rvg2004: Int)

/**
 * A word form of rv_1858 or rv_1909 that rvg_2004 does not have (WI-022). [modern], [rule] and [modernCounts] are null
 * for class C.
 */
data class Candidate(
    val variant: String,
    val confidence: Confidence,
    val modern: String?,
    val rule: String?,
    val alternatives: List<String>,
    val rv1858: VariantStat,
    val rv1909: VariantStat,
    val modernCounts: ModernCounts?
) {
    val total: Int get() = rv1858.count + rv1909.count

    /** Percent of the uses that start with a capital letter: a high value points to a proper name. */
    val capitalizedPercent: Int get() = (rv1858.capitalized + rv1909.capitalized) * PERCENT / total
}

/** A form joined by a hyphen or an apostrophe in the raw text of rv_1858 or rv_1909. */
data class JoinedForm(
    val joined: String,
    val count1858: Int,
    val count1909: Int,
    val concatenated: String,
    val concatenatedInModern: Boolean
)
