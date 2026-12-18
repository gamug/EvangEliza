package io.github.gamug.evangeliza.domain.annotations

/** Domain layer: a position in a chapter: a verse number and a UTF-16 offset into its text. */
data class TextPoint(val verse: Int, val offset: Int) : Comparable<TextPoint> {
    init {
        require(verse >= 1) { "verse out of range: $verse" }
        require(offset >= 0) { "offset out of range: $offset" }
    }

    override fun compareTo(other: TextPoint): Int =
        compareValuesBy(this, other, TextPoint::verse, TextPoint::offset)
}
