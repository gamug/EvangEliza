package io.github.gamug.evangeliza.core.text.spelling

private const val RESOURCE = "/io/github/gamug/evangeliza/core/text/spelling/old-spelling-map.tsv"

/**
 * The reviewed map from old spellings to modern forms (WI-022), loaded once from the TSV resource. It holds word
 * forms only and starts empty until the review is done.
 */
object OldSpellingMap {
    val entries: Map<String, String> by lazy {
        val stream =
            checkNotNull(OldSpellingMap::class.java.getResourceAsStream(RESOURCE)) {
                "Missing resource $RESOURCE"
            }
        OldSpellingMapParser.parse(stream.use { it.readBytes().toString(Charsets.UTF_8) })
    }

    /** The modern form of a normalized [word]; a word that is not in the map comes back unchanged. */
    fun modernFormOf(word: String): String = entries[word] ?: word
}
