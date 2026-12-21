package io.github.gamug.evangeliza.core.text

/** Finds the words of a verbatim text that match a set of normalized words. */
object WordMarker {
    /**
     * The spans, in text order, of the words whose normalized form, or any space-separated part of it, is in
     * [words]. [words] holds normalized words, as [TextNormalizer] writes them.
     */
    fun marks(text: String, words: Set<String>): List<WordSpan> {
        if (words.isEmpty()) return emptyList()
        return NormalizedWords.of(text)
            .filter { word -> word.form.split(' ').any { it in words } }
            .map { it.span }
    }
}
