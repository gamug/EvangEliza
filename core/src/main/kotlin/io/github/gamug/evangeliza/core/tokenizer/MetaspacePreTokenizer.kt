package io.github.gamug.evangeliza.core.tokenizer

/** The Metaspace pre-tokenizer: replacement U+2581, prepend scheme "always", split merged with next. */
internal object MetaspacePreTokenizer {
    const val REPLACEMENT = '\u2581'

    /** Splits a normalized segment into pieces that each start with the replacement; "" gives no piece. */
    fun split(segment: String): List<String> {
        if (segment.isEmpty()) return emptyList()
        val replaced = segment.replace(' ', REPLACEMENT)
        val prefixed = if (replaced[0] == REPLACEMENT) replaced else REPLACEMENT + replaced
        val pieces = ArrayList<String>()
        var start = 0
        for (index in 1 until prefixed.length) {
            if (prefixed[index] == REPLACEMENT) {
                pieces.add(prefixed.substring(start, index))
                start = index
            }
        }
        pieces.add(prefixed.substring(start))
        return pieces
    }
}
