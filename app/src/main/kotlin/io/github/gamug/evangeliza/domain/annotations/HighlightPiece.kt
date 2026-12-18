package io.github.gamug.evangeliza.domain.annotations

/**
 * Domain layer: the part of one verse to paint. [start] and [end] are UTF-16 offsets into the verse
 * text of the open version; a whole verse is 0 to the text length. [wholeVerse] is true when the
 * exact words cannot be shown.
 */
data class HighlightPiece(
    val highlightId: Long,
    val color: HighlightColor,
    val start: Int,
    val end: Int,
    val wholeVerse: Boolean
)
