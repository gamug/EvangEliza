package io.github.gamug.evangeliza.core.tokenizer

/** A tokenizer file is invalid, or it uses a feature that this tokenizer does not implement. */
class TokenizerFormatException(message: String, cause: Throwable? = null) :
    IllegalArgumentException(message, cause)

/** Throws a [TokenizerFormatException]; a function so that callers do not pile up `throw` statements. */
internal fun tokenizerFormatError(message: String, cause: Throwable? = null): Nothing =
    throw TokenizerFormatException(message, cause)
