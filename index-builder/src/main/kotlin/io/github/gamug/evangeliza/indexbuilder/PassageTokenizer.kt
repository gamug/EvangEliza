package io.github.gamug.evangeliza.indexbuilder

/** Turns the text of one passage input into token ids. The real implementation is the `core` E5 tokenizer. */
fun interface PassageTokenizer {
    fun encode(text: String): IntArray
}
