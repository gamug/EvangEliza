package io.github.gamug.evangeliza.core.text

import java.text.Normalizer
import java.util.Locale

private const val COMBINING_TILDE = 0x0303
private const val ENYE = 'ñ'

/**
 * Normalizer v1 (adr-016, Q18): the form of a text that search compares. It is not the tokenizer's normalizer.
 *
 * The text is lowercased and loses its accents, but ñ stays distinct from n. Format characters, such as the soft
 * hyphen, are removed. Every other character that is not a letter or a digit separates words with a single space.
 */
object TextNormalizer {
    /** Stored with each imported version, so a change of these rules causes a new import. */
    const val NORMALIZATION_VERSION = 1

    /** Returns [text] normalized. Normalizing the result again does not change it. */
    fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        val out = StringBuilder(decomposed.length)
        var separated = false
        var base = 0 // the last character that was not dropped
        var index = 0
        while (index < decomposed.length) {
            val codePoint = decomposed.codePointAt(index)
            when {
                // Only dropped characters can stand between this tilde and its n, so the n was written last.
                codePoint == COMBINING_TILDE && base == 'n'.code -> {
                    out.setCharAt(out.lastIndex, ENYE)
                    base = ENYE.code
                }

                isDropped(codePoint) -> Unit

                Character.isLetterOrDigit(codePoint) -> {
                    if (separated && out.isNotEmpty()) out.append(' ')
                    separated = false
                    out.appendCodePoint(codePoint)
                }

                else -> separated = true
            }
            if (!isDropped(codePoint)) base = codePoint
            index += Character.charCount(codePoint)
        }
        return out.toString()
    }

    private fun isDropped(codePoint: Int): Boolean {
        val type = Character.getType(codePoint)
        return type == Character.NON_SPACING_MARK.toInt() || type == Character.FORMAT.toInt()
    }
}
