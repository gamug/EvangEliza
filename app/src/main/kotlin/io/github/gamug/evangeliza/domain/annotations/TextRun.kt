package io.github.gamug.evangeliza.domain.annotations

/** Domain layer: the characters from [start], inclusive, to [end], exclusive. */
internal data class TextRun(val start: TextPoint, val end: TextPoint) {
    val isEmpty: Boolean get() = start >= end
}
