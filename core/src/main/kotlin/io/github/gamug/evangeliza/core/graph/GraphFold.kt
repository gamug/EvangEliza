package io.github.gamug.evangeliza.core.graph

import java.text.Normalizer

/**
 * P's label fold (`graph_store.fold`): `casefold`, then NFKD, then every combining mark removed, then NFC. So
 * "Mois\u00e9s" and "moises" compare equal, and the sharp s and the ligatures become letters. The letter AE is
 * NOT split into "ae" (it only gets lower case), exactly as in P.
 *
 * The records of P come from Python with Unicode 15.0.0. This fold runs on `java.text.Normalizer`, which is ICU
 * on Android, so the data version is the one of the phone: API 26 has an older one. The differences that can
 * matter are listed here, and none of them touches the Latin letters of the English labels:
 * - New characters of Unicode 10 to 15 are treated as they are by the phone's tables, so a letter that did not
 *   exist there is not folded. The fold of the labels that the exporter wrote is in the `folded` column, so the
 *   app folds only what the Reader types.
 * - Python's `casefold` uses the full case folding. This code uses the simple lower case of each code point plus
 *   the full foldings that matter for European words (the sharp s, the final sigma, the Greek letters with an
 *   iota below, and the Cyrillic letters U+1C80 to U+1C88).
 *   The Cherokee letters, which Python folds to upper case, are not handled.
 * - Python removes the marks whose combining class is not zero. The test for that class is made here with a
 *   canonical reordering probe, so it follows the phone's tables as well.
 */
object GraphFold {
    private const val IOTA_SUBSCRIPT = 0x0345
    private const val GREEK_IOTA = 0x03B9
    private const val FIRST_WITH_IOTA = 0x1F80
    private const val LAST_WITH_IOTA = 0x1FFC
    private const val SHARP_S = 0xDF
    private const val CAPITAL_SHARP_S = 0x1E9E
    private val SINGLE_FOLDINGS =
        mapOf(
            '\u03C2' to '\u03C3', // final sigma
            '\u03D0' to '\u03B2', // beta symbol
            '\u03D1' to '\u03B8', // theta symbol
            '\u03D5' to '\u03C6', // phi symbol
            '\u03D6' to '\u03C0', // pi symbol
            '\u03F0' to '\u03BA', // kappa symbol
            '\u03F1' to '\u03C1', // rho symbol
            '\u1C80' to '\u0432', // Cyrillic rounded ve
            '\u1C81' to '\u0434', // long-legged de
            '\u1C82' to '\u043E', // narrow o
            '\u1C83' to '\u0441', // wide es
            '\u1C84' to '\u0442', // tall te
            '\u1C85' to '\u0442', // three-legged te
            '\u1C86' to '\u044A', // tall hard sign
            '\u1C87' to '\u0463', // tall yat
            '\u1C88' to '\uA64B' // unblended uk
        )

    /** The text in lower case without accents. */
    fun fold(text: String): String {
        val lowered = StringBuilder(text.length)
        forEachCodePoint(text) { lowered.append(caseFold(it)) }
        val decomposed = Normalizer.normalize(lowered, Normalizer.Form.NFKD)
        val kept = StringBuilder(decomposed.length)
        forEachCodePoint(decomposed) { if (!isCombining(it)) kept.appendCodePoint(it) }
        return Normalizer.normalize(kept, Normalizer.Form.NFC)
    }

    /** The text without the white space at both ends, as Python's `str.strip()` sees white space. */
    fun trimmed(text: String): String = text.trim { isPythonSpace(it) }

    private fun isPythonSpace(char: Char): Boolean =
        Character.isWhitespace(char) || Character.isSpaceChar(char) || char == '\u0085'

    private inline fun forEachCodePoint(text: CharSequence, action: (Int) -> Unit) {
        var index = 0
        while (index < text.length) {
            val codePoint = Character.codePointAt(text, index)
            action(codePoint)
            index += Character.charCount(codePoint)
        }
    }

    private fun caseFold(codePoint: Int): CharSequence = when {
        codePoint == SHARP_S || codePoint == CAPITAL_SHARP_S -> "ss"

        codePoint == IOTA_SUBSCRIPT -> String(Character.toChars(GREEK_IOTA))

        isSingleFolding(codePoint) -> SINGLE_FOLDINGS.getValue(codePoint.toChar()).toString()

        codePoint in FIRST_WITH_IOTA..LAST_WITH_IOTA -> withIotaLetter(
            Character.toLowerCase(codePoint)
        )

        else -> String(Character.toChars(Character.toLowerCase(codePoint)))
    }

    private fun isSingleFolding(codePoint: Int): Boolean =
        Character.isBmpCodePoint(codePoint) && codePoint.toChar() in SINGLE_FOLDINGS

    /** A Greek letter with an iota below folds to the letter followed by a full iota. */
    private fun withIotaLetter(lowerCase: Int): CharSequence =
        Normalizer.normalize(String(Character.toChars(lowerCase)), Normalizer.Form.NFD)
            .replace(IOTA_SUBSCRIPT.toChar(), GREEK_IOTA.toChar())

    /**
     * True when the canonical combining class of the code point is not zero (what Python's
     * `unicodedata.combining` reports). A mark with a class below 240 is moved before U+0345 by the canonical
     * ordering; a mark with class zero stays behind it.
     */
    private fun isCombining(codePoint: Int): Boolean =
        isMark(codePoint) && (codePoint == IOTA_SUBSCRIPT || isOrderedBeforeIota(codePoint))

    private fun isMark(codePoint: Int): Boolean = when (Character.getType(codePoint)) {
        Character.NON_SPACING_MARK.toInt(),
        Character.COMBINING_SPACING_MARK.toInt(),
        Character.ENCLOSING_MARK.toInt() -> true

        else -> false
    }

    /** A mark with a class below 240 is moved before U+0345 by the canonical ordering; class zero stays. */
    private fun isOrderedBeforeIota(codePoint: Int): Boolean {
        val probe = String(Character.toChars(IOTA_SUBSCRIPT)) + String(Character.toChars(codePoint))
        return Normalizer.normalize(probe, Normalizer.Form.NFD).codePointAt(0) != IOTA_SUBSCRIPT
    }
}
