package io.github.gamug.evangeliza.ui.reader

import androidx.compose.ui.text.TextRange
import io.github.gamug.evangeliza.domain.annotations.TextPoint
import io.github.gamug.evangeliza.domain.annotations.TextSpan
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import kotlin.math.max

/** The characters of [span]'s verse that the decorative initial holds: 0 except verse 1 with a drop cap. */
internal fun ChapterParagraph.cutOf(span: VerseSpan): Int =
    if (span == verseSpans.firstOrNull()) initial?.length ?: 0 else 0

/**
 * The verse whose number, gap, words or trailing space hold paragraph [offset]; offsets past the
 * end belong to the last verse. Null for an empty paragraph.
 */
internal fun ChapterParagraph.verseAt(offset: Int): Int? =
    (verseSpans.lastOrNull { it.numberStart <= offset } ?: verseSpans.firstOrNull())?.verse

private fun ChapterParagraph.lengthOf(span: VerseSpan): Int =
    span.end - span.textStart + cutOf(span)

/**
 * The paragraph [range] as a TextSpan of [chapter]. A start in a number or its gap begins at the
 * start of that verse, which includes the initial; a start in the trailing space begins at the
 * next verse. An end in a number or its gap closes the verse before. Null when no words are left.
 */
internal fun ChapterParagraph.textSpanOf(range: TextRange, chapter: Chapter): TextSpan? {
    val start = startPoint(range.min)
    val end = endPoint(range.max)
    return if (start != null && end != null && start < end) {
        TextSpan(chapter.version.code, ChapterRef(chapter.book.number, chapter.number), start, end)
    } else {
        null
    }
}

private fun ChapterParagraph.startPoint(offset: Int): TextPoint? {
    val index = verseSpans.indexOfLast { it.numberStart <= offset }.coerceAtLeast(0)
    val span = verseSpans.getOrNull(index) ?: return null
    return when {
        offset <= span.textStart -> TextPoint(span.verse, 0)

        offset <= span.end -> TextPoint(span.verse, offset - span.textStart + cutOf(span))

        else -> verseSpans.getOrNull(index + 1)?.let { TextPoint(it.verse, 0) }
            ?: TextPoint(span.verse, lengthOf(span))
    }
}

private fun ChapterParagraph.endPoint(offset: Int): TextPoint? {
    val index = verseSpans.indexOfLast { it.numberStart <= offset }.coerceAtLeast(0)
    val span = verseSpans.getOrNull(index) ?: return null
    return when {
        offset <= span.textStart -> verseSpans.getOrNull(index - 1)?.let {
            TextPoint(it.verse, lengthOf(it))
        }

        offset <= span.end -> TextPoint(span.verse, offset - span.textStart + cutOf(span))

        else -> TextPoint(span.verse, lengthOf(span))
    }
}

/** A part of the paragraph to paint; [coversInitial] paints the box of the drop cap too. */
internal data class PaintRange(val range: TextRange, val coversInitial: Boolean)

/**
 * Verse-text offsets [start, end) of [verse] as paragraph offsets. Offsets inside the initial
 * clamp to where the words start. Null when the verse is not in the paragraph or nothing is left.
 */
internal fun ChapterParagraph.paintRangeOf(verse: Int, start: Int, end: Int): PaintRange? {
    val span = verseSpans.firstOrNull { it.verse == verse } ?: return null
    val cut = cutOf(span)
    val from = span.textStart + max(0, start - cut)
    val until = span.textStart + max(0, end - cut)
    val coversInitial = cut > 0 && start < cut
    return if (from < until || coversInitial) {
        PaintRange(TextRange(from, until), coversInitial)
    } else {
        null
    }
}
