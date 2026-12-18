package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.reading.ChapterRef

/**
 * Domain layer: a run of words selected in one version. Offsets are UTF-16 code units into the
 * verbatim verse text of that version; [start] is inclusive in the first verse and [end] exclusive
 * in the last one. The verse number is never counted.
 */
data class TextSpan(
    val versionCode: String,
    val ref: ChapterRef,
    val start: TextPoint,
    val end: TextPoint
) {
    init {
        require(start < end) { "empty span" }
    }

    val verses: VerseRange
        get() = VerseRange(
            VerseId(ref.book, ref.chapter, start.verse),
            VerseId(ref.book, ref.chapter, end.verse)
        )
}
