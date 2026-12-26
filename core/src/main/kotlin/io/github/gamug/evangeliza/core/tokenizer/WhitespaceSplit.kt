package io.github.gamug.evangeliza.core.tokenizer

/** The WhitespaceSplit pre-tokenizer: splits on White_Space characters, drops empty words. */
internal object WhitespaceSplit {
    /** Returns the words of [text]. Every White_Space char is in the BMP, so a Char at a time is exact. */
    fun split(text: String): List<String> {
        val words = ArrayList<String>()
        var start = -1
        for (index in text.indices) {
            if (isUnicodeWhiteSpace(text[index])) {
                if (start >= 0) words.add(text.substring(start, index))
                start = -1
            } else if (start < 0) {
                start = index
            }
        }
        if (start >= 0) words.add(text.substring(start))
        return words
    }
}
