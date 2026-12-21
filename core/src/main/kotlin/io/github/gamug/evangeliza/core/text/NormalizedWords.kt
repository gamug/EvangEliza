package io.github.gamug.evangeliza.core.text

/** One verbatim word and its normalized [form]. */
data class NormalizedWord(val span: WordSpan, val form: String)

/**
 * Splits a verbatim text into words and gives each one its normalized form (accents, case, ñ and the
 * old-spelling map applied, as in [TextNormalizer]). A word is a maximal run of letters, digits and dropped
 * characters (nonspacing marks and format characters). Runs whose form is empty are skipped.
 */
object NormalizedWords {
    fun of(text: String): List<NormalizedWord> {
        val words = ArrayList<NormalizedWord>()
        var start = -1
        var index = 0
        while (index < text.length) {
            val codePoint = text.codePointAt(index)
            val inWord = isDropped(codePoint) || Character.isLetterOrDigit(codePoint)
            if (inWord && start < 0) start = index
            if (!inWord && start >= 0) {
                add(words, text, start, index)
                start = -1
            }
            index += Character.charCount(codePoint)
        }
        if (start >= 0) add(words, text, start, text.length)
        return words
    }

    private fun add(words: MutableList<NormalizedWord>, text: String, start: Int, end: Int) {
        val form = TextNormalizer.normalize(text.substring(start, end))
        if (form.isNotEmpty()) words.add(NormalizedWord(WordSpan(start, end), form))
    }
}
