package io.github.gamug.evangeliza.domain.annotations

/**
 * Domain layer: the exact words of a highlight in the version where it was made. [textHash] is the
 * fingerprint of the words; the text itself is never stored.
 */
data class ExactWords(
    val versionCode: String,
    val start: TextPoint,
    val end: TextPoint,
    val textHash: String
)
