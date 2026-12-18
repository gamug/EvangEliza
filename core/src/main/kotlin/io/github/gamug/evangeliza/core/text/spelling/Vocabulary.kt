package io.github.gamug.evangeliza.core.text.spelling

import io.github.gamug.evangeliza.core.text.TextNormalizer

private val TOKEN = Regex("[\\p{L}\\p{M}\\p{N}\\p{Cf}]+")
private val JOINED_FORM = Regex("\\p{L}+(?:['’-]\\p{L}+)+")
private val PIECE_SEPARATOR = Regex("['’-]")

/**
 * The word forms of one Bible version with their counts (WI-022). [counts] holds every normalized word form,
 * [capitalized] how often a form started with a capital letter in the raw text, and [joined] the forms joined by a
 * hyphen or an apostrophe in the raw text, such as `aa-bb`, which the normalizer splits into two words.
 */
class Vocabulary(
    val counts: Map<String, Int>,
    val capitalized: Map<String, Int>,
    val joined: Map<String, Int>
)

/** Collects the word forms of the verse texts passed to [add]. Holds forms and counts only, never text. */
class VocabularyBuilder {
    private val counts = HashMap<String, Int>()
    private val capitalized = HashMap<String, Int>()
    private val joined = HashMap<String, Int>()

    /** Adds the words of one verse text. A token is a longest run of letters, marks, numbers and format characters. */
    fun add(raw: String) {
        TOKEN.findAll(raw).forEach { addToken(it.value) }
        JOINED_FORM.findAll(raw).forEach { addJoined(it.value) }
    }

    fun build(): Vocabulary = Vocabulary(counts.toMap(), capitalized.toMap(), joined.toMap())

    private fun addToken(token: String) {
        val pieces = TextNormalizer.normalizeWithoutMap(token).split(' ').filter { it.isNotEmpty() }
        val first = token.codePointAt(0)
        pieces.forEachIndexed { index, piece ->
            counts.merge(piece, 1, Int::plus)
            if (index == 0 && (Character.isUpperCase(first) || Character.isTitleCase(first))) {
                capitalized.merge(piece, 1, Int::plus)
            }
        }
    }

    private fun addJoined(run: String) {
        val pieces = run.split(PIECE_SEPARATOR).map { TextNormalizer.normalizeWithoutMap(it) }
        if (pieces.any { it.isEmpty() || ' ' in it }) return
        joined.merge(pieces.joinToString("-"), 1, Int::plus)
    }
}
