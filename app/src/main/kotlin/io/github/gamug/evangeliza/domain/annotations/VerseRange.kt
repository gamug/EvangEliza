package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.reading.ChapterRef

/** Domain layer: one verse or a contiguous range inside one chapter. */
data class VerseRange(val first: VerseId, val last: VerseId) {
    init {
        require(first.book == last.book && first.chapter == last.chapter) {
            "a range stays inside one chapter: $first..$last"
        }
        require(first <= last) { "range out of order: $first..$last" }
    }

    val ref: ChapterRef get() = ChapterRef(first.book, first.chapter)

    val numbers: IntRange get() = first.verse..last.verse

    fun intersects(other: VerseRange): Boolean =
        ref == other.ref && first <= other.last && other.first <= last
}
