package io.github.gamug.evangeliza.core.reference

import io.github.gamug.evangeliza.core.text.TextNormalizer

private const val FIRST = 1
private const val SECOND = 2
private const val THIRD = 3
private const val OF = "de"

private val DIGIT_SUFFIXES = listOf("", "º", "ª", "o", "a", "er", "ra")

private val WORD_ORDINALS = mapOf(
    "i" to FIRST,
    "ii" to SECOND,
    "iii" to THIRD,
    "primer" to FIRST,
    "primera" to FIRST,
    "primero" to FIRST,
    "segundo" to SECOND,
    "segunda" to SECOND,
    "tercer" to THIRD,
    "tercera" to THIRD,
    "tercero" to THIRD
)

/** Every written form of a leading ordinal, in its normalized spelling, with its digit. */
private val ORDINALS: Map<String, String> = buildMap {
    for (digit in FIRST..THIRD) {
        for (suffix in DIGIT_SUFFIXES) put("$digit$suffix", digit.toString())
    }
    for ((word, digit) in WORD_ORDINALS) put(word, digit.toString())
}

/**
 * The form of a book name that references compare (WI-023): normalized with the same rules on both sides, a leading
 * ordinal written as a digit, and no spaces. "Primera de Juan", "I Juan", "1º Juan", "1 Jn" and "1Jn" give the keys
 * "1juan" and "1jn", the two spellings the alias table lists. The old-spelling map is not applied on purpose: it is
 * for verse text, not for book names.
 */
object BookKey {
    fun of(text: String): String {
        val words = TextNormalizer.normalizeWithoutMap(text).split(' ').filter { it.isNotEmpty() }
        val digit = words.firstOrNull()?.let { ORDINALS[it] } ?: return words.joinToString("")
        val tail = words.drop(1).let { if (it.size > 1 && it.first() == OF) it.drop(1) else it }
        return digit + tail.joinToString("")
    }
}
