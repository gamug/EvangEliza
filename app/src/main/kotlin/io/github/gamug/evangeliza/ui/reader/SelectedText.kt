package io.github.gamug.evangeliza.ui.reader

import androidx.compose.ui.text.TextRange

/** The words a free selection covers, without verse numbers, and the verses it touches. */
internal data class SelectedText(val firstVerse: Int, val lastVerse: Int, val text: String) {
    val isOneVerse: Boolean get() = firstVerse == lastVerse
}

/**
 * Turns [range] (offsets in the paragraph text) into the text to copy: verse numbers and the
 * gap after them are left out, the decorative initial is put back when the range covers where
 * verse 1 starts, and the verses are joined by the one space the paragraph holds. A verse
 * counts only when the range covers some of its words. Null when no word is selected.
 */
internal fun ChapterParagraph.selectedText(range: TextRange): SelectedText? {
    val pieces = verseSpans.mapNotNull { span -> pieceOf(span, range)?.let { span.verse to it } }
    val text = pieces.joinToString(" ") { it.second }.trim()
    return if (text.isEmpty()) {
        null
    } else {
        SelectedText(pieces.first().first, pieces.last().first, text)
    }
}

private fun ChapterParagraph.pieceOf(span: VerseSpan, range: TextRange): String? {
    val start = maxOf(range.min, span.textStart)
    val end = minOf(range.max, span.end)
    if (start >= end) return null
    val words = text.text.substring(start, end)
    val coversInitial = initial != null && span == verseSpans.first() && range.min <= span.textStart
    return if (coversInitial) initial + words else words
}
