package io.github.gamug.evangeliza.ui.reader

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.TextRange
import io.github.gamug.evangeliza.ui.theme.EvangelizaColors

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

/** How the tapped verses are painted: a fill, and a ring of [ringWidth] pixels around each. */
internal class VerseSelectionPaint(val fill: Color, val ring: Color, val ringWidth: Float)

/**
 * Paints the tapped [verses]. A verse in [marked] keeps its highlight: it gets the ring and no
 * fill.
 */
internal fun DrawScope.drawVerseSelection(
    layout: ChapterTextLayout,
    verses: Set<Int>,
    paint: VerseSelectionPaint,
    marked: Set<Int>
) {
    val ordered = layout.offsets.spans.map { it.verse }.filter { it in verses }
    ordered.zip(layout.verseHighlights(verses)).forEach { (verse, highlight) ->
        if (verse !in marked) drawHighlight(highlight, paint.fill)
        highlight.paths.forEach {
            drawPath(outlineOf(it), paint.ring, style = Stroke(paint.ringWidth))
        }
        highlight.initialBox?.let {
            drawRect(
                paint.ring,
                topLeft = it.topLeft,
                size = it.size,
                style = Stroke(paint.ringWidth)
            )
        }
    }
}

/** What [range] paints; the answer is kept while the layout is the same. */
internal fun ChapterTextLayout.markHighlight(range: PaintRange): SelectionHighlight =
    markCache.getOrPut(range) {
        val paths = listOfNotNull(
            side?.let { PlacedBlock(it, 0).pathOf(range.range) },
            rest?.let { PlacedBlock(it, offsets.restStart).pathOf(range.range) }
        )
        val box = geometry?.takeIf {
            range.coversInitial
        }?.let { Rect(0f, 0f, it.floatW, it.floatH) }
        SelectionHighlight(paths, box)
    }

/** The vertical centre of the line that holds [offset], in the coordinates of the drawn chapter. */
internal fun ChapterTextLayout.lineCenterY(offset: Int): Float? {
    val placed = placed(offset) ?: return null
    val result = placed.block.result
    val line = result.getLineForOffset(placed.local(offset))
    return placed.block.y + (result.getLineTop(line) + result.getLineBottom(line)) / 2f
}

/** Paints the highlights of [fade]: the kept ones whole, the added ones in and the removed ones out. */
internal fun DrawScope.drawMarks(
    layout: ChapterTextLayout,
    fade: MarkFade,
    colors: EvangelizaColors
) {
    val progress = fade.progress()
    fun paint(marks: List<PaintedMark>, alpha: Float) = marks.forEach {
        val color = colors.of(it.color).copy(alpha = alpha)
        drawHighlight(layout.markHighlight(it.range), color)
    }
    paint(fade.plan.removed, 1f - progress)
    paint(fade.plan.kept, 1f)
    paint(fade.plan.added, progress)
}

/** Draws [ribbon] in the room each bookmark placeholder took. */
internal fun DrawScope.drawRibbons(layout: ChapterTextLayout, ribbon: Painter, tint: Color) {
    listOfNotNull(layout.side, layout.rest).forEach { block ->
        block.result.placeholderRects.filterNotNull().forEach { rect ->
            translate(block.x + rect.left, block.y + rect.top) {
                with(ribbon) { draw(rect.size, colorFilter = ColorFilter.tint(tint)) }
            }
        }
    }
}

/** A dot of [radius] pixels, [offsetX] from the text, on the first line of each of [verses]. */
internal fun DrawScope.drawNoteDots(
    layout: ChapterTextLayout,
    verses: Set<Int>,
    color: Color,
    radius: Float,
    offsetX: Float
) {
    verses.forEach { verse ->
        val y = layout.offsets.verseStarts[verse]?.let { layout.lineCenterY(it) }
        if (y != null) drawCircle(color, radius, Offset(offsetX, y))
    }
}

// The union merges the rectangles of the lines into one outline.
private fun outlineOf(path: Path): Path = Path.combine(PathOperation.Union, path, path)
