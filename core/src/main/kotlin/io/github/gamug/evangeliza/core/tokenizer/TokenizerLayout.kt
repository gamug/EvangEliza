package io.github.gamug.evangeliza.core.tokenizer

/** The two tokenizer.json layouts this tokenizer accepts, each checked strictly. */
internal enum class TokenizerLayout(val collapseSpaces: Boolean, val whitespaceSplit: Boolean) {
    /** multilingual-e5-small: Precompiled then Replace, then Metaspace on the whole text (adr-012). */
    SMALL(collapseSpaces = true, whitespaceSplit = false),

    /** multilingual-e5-base: Precompiled, then WhitespaceSplit and Metaspace on each word (adr-020). */
    BASE(collapseSpaces = false, whitespaceSplit = true)
}
