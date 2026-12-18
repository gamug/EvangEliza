package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.core.bible.VerseId

// Removal of whole verses from a highlight (adr-017). `texts` maps verse numbers to the verbatim
// text of the version where the highlight was made.

/**
 * What is left of [draft] before and after the verses [removed]; a side with nothing left is null.
 * The outer ends of the words are kept. Without the text of the words as they were highlighted, a
 * side holds whole verses.
 */
internal fun verseRemainders(
    draft: HighlightDraft,
    removed: IntRange,
    texts: Map<Int, String>
): Pair<HighlightDraft?, HighlightDraft?> {
    val numbers = draft.verses.numbers
    val unchanged = draft.exact?.takeIf {
        TextFingerprint.of(texts, it.start, it.end) == it.textHash
    }
    val source = draft.copy(exact = unchanged)
    val left = numbers.first..minOf(numbers.last, removed.first - 1)
    val right = maxOf(numbers.first, removed.last + 1)..numbers.last
    return left.takeUnless { it.isEmpty() }?.let { narrowed(source, it, texts) } to
        right.takeUnless { it.isEmpty() }?.let { narrowed(source, it, texts) }
}

/** [draft], whose words are unchanged or null, narrowed to [verses]; null when no text is left. */
private fun narrowed(
    draft: HighlightDraft,
    verses: IntRange,
    texts: Map<Int, String>
): HighlightDraft? {
    val chapter = draft.verses.first
    val range = VerseRange(
        VerseId(chapter.book, chapter.chapter, verses.first),
        VerseId(chapter.book, chapter.chapter, verses.last)
    )
    val exact = draft.exact ?: return draft.copy(verses = range)
    val start = if (verses.first == exact.start.verse) exact.start else TextPoint(verses.first, 0)
    val end = if (verses.last == exact.end.verse) {
        exact.end
    } else {
        TextPoint(verses.last, texts.getValue(verses.last).length)
    }
    return TextFingerprint.of(texts, start, end)?.let { hash ->
        draft.copy(verses = range, exact = ExactWords(exact.versionCode, start, end, hash))
    }
}
