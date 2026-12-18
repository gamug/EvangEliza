package io.github.gamug.evangeliza.ui.reader

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextRange

/**
 * What each verse of [verses] paints, number included, in verse order. The last answer is kept
 * while the verses are the same, so a still selection is not measured again on every frame.
 */
internal fun ChapterTextLayout.verseHighlights(verses: Set<Int>): List<SelectionHighlight> {
    val cached = versesCache
    if (cached != null && cached.first == verses) return cached.second
    val highlights = offsets.spans.filter { it.verse in verses }.map {
        highlight(TextRange(it.numberStart, it.end))
    }
    return highlights.also { versesCache = verses to it }
}

/** The bottom of the last line of [verse], in the coordinates of the drawn chapter. */
internal fun ChapterTextLayout.verseBottom(verse: Int): Float? {
    val span = offsets.spans.firstOrNull { it.verse == verse } ?: return null
    val offset = (span.end - 1).coerceAtLeast(span.numberStart)
    val block = if (side != null && offset < offsets.sideEnd) side else rest
    val local = if (block === rest) offset - offsets.restStart else offset
    return block?.let {
        it.y +
            it.result.getLineBottom(it.result.getLineForOffset(local.coerceAtLeast(0)))
    }
}

/** Fills the [highlights] with [fill] and outlines each one with a ring of [ringWidth] pixels. */
internal fun DrawScope.drawVerseSelection(
    highlights: List<SelectionHighlight>,
    fill: Color,
    ring: Color,
    ringWidth: Float
) {
    highlights.forEach { highlight ->
        drawHighlight(highlight, fill)
        highlight.paths.forEach { drawPath(outlineOf(it), ring, style = Stroke(ringWidth)) }
        highlight.initialBox?.let {
            drawRect(ring, topLeft = it.topLeft, size = it.size, style = Stroke(ringWidth))
        }
    }
}

// The union merges the rectangles of the lines into one outline.
private fun outlineOf(path: Path): Path = Path.combine(PathOperation.Union, path, path)
