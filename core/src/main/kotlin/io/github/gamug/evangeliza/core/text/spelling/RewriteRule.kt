package io.github.gamug.evangeliza.core.text.spelling

/**
 * One old-spelling rewrite on normalized word forms (WI-022). [pattern] must replace with the literal [replacement];
 * a context goes in a lookahead or lookbehind.
 */
class RewriteRule(val label: String, pattern: String, private val replacement: String) {
    private val regex = Regex(pattern)

    /** Every form that one use of the rule gives: each single match replaced alone, and all matches replaced. */
    fun rewrites(input: String): Set<String> {
        val out = LinkedHashSet<String>()
        regex.findAll(input).forEach { out.add(input.replaceRange(it.range, replacement)) }
        if (regex.containsMatchIn(input)) out.add(regex.replace(input, replacement))
        out.remove(input)
        out.remove("")
        return out
    }
}

private const val CONSONANT = "bcdfghjklmnñpqrstvwxyz"
private const val DOUBLE_CONSONANTS = "bdfghjkmpqstvwxyz"

/** The class A rules, in the order that the proposer tries them. */
object SpellingRules {
    private val doubles = DOUBLE_CONSONANTS.map { RewriteRule("DOUBLE", "$it$it", "$it") }

    val ALL: List<RewriteRule> =
        listOf(
            RewriteRule("X_J", "x", "j"),
            RewriteRule("S_X", "s(?=[$CONSONANT])", "x"),
            RewriteRule("C_Z", "c", "z"),
            RewriteRule("C_Z", "z", "c"),
            RewriteRule("G_J", "g(?=[ei])", "j"),
            RewriteRule("PH_F", "ph", "f"),
            RewriteRule("TH_T", "th", "t"),
            RewriteRule("CH_C", "ch(?=[${CONSONANT}aou])", "c"),
            RewriteRule("RH_R", "rh", "r"),
            RewriteRule("NN_ENYE", "nn", "ñ"),
            RewriteRule("Y_I", "y", "i"),
            RewriteRule("Y_I", "i", "y"),
            RewriteRule("H_INIT", "^h(?=.)", ""),
            RewriteRule("H_INIT", "^(?=[aeiou])", "h"),
            RewriteRule("F_H", "^f", "h"),
            RewriteRule("B_V", "b", "v"),
            RewriteRule("B_V", "v", "b"),
            RewriteRule("U_V", "u", "v"),
            RewriteRule("U_V", "v", "u"),
            RewriteRule("I_J", "i", "j"),
            RewriteRule("QU_CU", "qua", "cua"),
            RewriteRule("QU_CU", "quo", "cuo"),
            RewriteRule("ADO_AO", "ao$", "ado")
        ) + doubles
}
