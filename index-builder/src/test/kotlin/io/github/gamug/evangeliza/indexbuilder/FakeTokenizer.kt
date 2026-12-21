package io.github.gamug.evangeliza.indexbuilder

/** Invented tokenizer: a start id, one id per space-separated word, an end id. Records every input it sees. */
class FakeTokenizer : PassageTokenizer {
    val seen = ArrayList<String>()

    override fun encode(text: String): IntArray {
        seen += text
        val words = text.split(' ').map { Math.floorMod(it.hashCode(), WORD_IDS) + FIRST_WORD }
        return (listOf(START) + words + listOf(END)).toIntArray()
    }

    private companion object {
        const val START = 0
        const val END = 2
        const val FIRST_WORD = 3
        const val WORD_IDS = 1000
    }
}
