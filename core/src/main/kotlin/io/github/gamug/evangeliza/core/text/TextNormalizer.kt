package io.github.gamug.evangeliza.core.text

import io.github.gamug.evangeliza.core.text.spelling.OldSpellingMap
import java.text.Normalizer
import java.util.Locale

private const val COMBINING_TILDE = 0x0303
private const val ENYE = 'ñ'

/**
 * Normalizer v2 (adr-016, Q18, WI-022): the form of a text that search compares. It is not the tokenizer's normalizer.
 *
 * The text is lowercased and loses its accents, but ñ stays distinct from n. Format characters, such as the soft
 * hyphen, are removed. Every other character that is not a letter or a digit separates words with a single space.
 * Then each word is replaced by its modern form from [OldSpellingMap]. The map is applied per word after the rules
 * above, and the result is still idempotent because map keys and values are normalized and chains are forbidden.
 */
object TextNormalizer {
    /** Stored with each imported version, so a change of these rules causes a new import. */
    const val NORMALIZATION_VERSION = 2

    /** Returns [text] normalized. Normalizing the result again does not change it. */
    fun normalize(text: String): String {
        val plain = normalizeWithoutMap(text)
        if (plain.isEmpty()) return plain
        return plain.split(' ').joinToString(" ") { OldSpellingMap.modernFormOf(it) }
    }

    /**
     * The v1 rules alone, without the old-spelling map. The map's parser and the candidate finder need it, because
     * they work on the forms before the map is applied.
     */
    internal fun normalizeWithoutMap(text: String): String {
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
}

/** True for a character the normalizer removes: a nonspacing mark or a format character. */
internal fun isDropped(codePoint: Int): Boolean {
    val type = Character.getType(codePoint)
    return type == Character.NON_SPACING_MARK.toInt() || type == Character.FORMAT.toInt()
}
