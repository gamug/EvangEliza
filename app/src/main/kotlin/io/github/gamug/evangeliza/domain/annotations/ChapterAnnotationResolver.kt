package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.Verse

/**
 * Domain layer: what to show on each verse of [chapter]. A highlight paints its exact words in the
 * version where it was made while they are unchanged, and its whole verses otherwise. Whole-verse
 * pieces are painted first, then exact ones; within each, the newest is on top.
 */
internal fun resolveChapter(chapter: Chapter, stored: StoredAnnotations): ChapterAnnotations {
    val ref = ChapterRef(chapter.book.number, chapter.number)
    val texts = chapter.verses.associate { it.id.verse to it.text }
    val painted = stored.highlights
        .filter { it.draft.verses.ref == ref }
        .map { it to exactIn(it, chapter.version.code, texts) }
        .sortedWith(
            compareBy<Pair<StoredHighlight, ExactWords?>> { it.second != null }
                .thenBy { it.first.stamps.updatedAt }
                .thenBy { it.first.id }
        )
    val verses = chapter.verses.associate { verse ->
        val number = verse.id.verse
        number to VerseAnnotations(
            bookmarked = verse.id in stored.bookmarks,
            highlights = painted.mapNotNull { (highlight, exact) ->
                piece(verse, highlight, exact)
            },
            noteIds = stored.notes
                .filter { it.verses.ref == ref && number in it.verses.numbers }
                .map { it.id }
        )
    }.filterValues { it != VerseAnnotations.NONE }
    return ChapterAnnotations(chapter.version.code, verses, stored.notes, stored.highlights)
}

private fun exactIn(
    highlight: StoredHighlight,
    versionCode: String,
    texts: Map<Int, String>
): ExactWords? = highlight.draft.exact?.takeIf {
    it.versionCode == versionCode && TextFingerprint.of(texts, it.start, it.end) == it.textHash
}

private fun piece(verse: Verse, highlight: StoredHighlight, exact: ExactWords?): HighlightPiece? {
    val number = verse.id.verse
    if (number !in highlight.draft.verses.numbers) return null
    val start = exact?.start?.takeIf { it.verse == number }?.offset ?: 0
    val end = exact?.end?.takeIf { it.verse == number }?.offset ?: verse.text.length
    val color = highlight.draft.color
    return HighlightPiece(highlight.id, color, start, end, wholeVerse = exact == null)
        .takeIf { start < end }
}
