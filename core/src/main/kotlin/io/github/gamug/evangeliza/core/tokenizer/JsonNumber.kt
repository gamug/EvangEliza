package io.github.gamug.evangeliza.core.tokenizer

/** A JSON number in a [readTree] result, kept as its literal text so that no precision is lost. */
internal data class JsonNumber(val literal: String) {
    override fun toString(): String = literal
}
