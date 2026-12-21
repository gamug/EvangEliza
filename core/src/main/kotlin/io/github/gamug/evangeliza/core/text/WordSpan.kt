package io.github.gamug.evangeliza.core.text

/** A run of a verbatim text. Offsets are UTF-16 code units; [start] is inclusive and [end] exclusive. */
data class WordSpan(val start: Int, val end: Int) {
    init {
        require(start in 0 until end) { "empty or negative span" }
    }
}
