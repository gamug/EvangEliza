package io.github.gamug.evangeliza.ui.reader

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.TextRange

/** A block, with the paragraph offset where its text begins. */
private class PlacedBlock(val block: TextBlock, val shift: Int) {
    val length: Int get() = block.result.layoutInput.text.length

    fun local(offset: Int): Int = (offset - shift).coerceIn(0, length)
}

private fun ChapterTextLayout.placed(offset: Int, earlier: Boolean = false): PlacedBlock? {
    val inSide = if (earlier) offset <= offsets.sideEnd else offset < offsets.sideEnd
    return when {
        side != null && (inSide || rest == null) -> PlacedBlock(side, 0)
        rest != null -> PlacedBlock(rest, offsets.restStart)
        else -> null
    }
}

private fun ChapterTextLayout.onInitial(position: Offset): Boolean =
    geometry != null && position.x < geometry.floatW && position.y < geometry.floatH

/**
 * The paragraph offset under [position], which is in the coordinates of the drawn chapter. A
 * point on the decorative initial maps to where the words of verse 1 start.
 */
internal fun ChapterTextLayout.offsetAt(position: Offset): Int = when {
    onInitial(position) -> offsets.spans.firstOrNull()?.textStart ?: 0
    side != null && (rest == null || position.y < rest.y) -> side.offsetAt(position)
    rest != null -> rest.offsetAt(position) + offsets.restStart
    else -> 0
}

private fun TextBlock.offsetAt(position: Offset): Int =
    result.getOffsetForPosition(Offset(position.x - x, position.y - y))

/**
 * The word at [offset], kept inside its verse. On a verse number it is the whole verse; a
 * collapsed range means there is no word there.
 */
internal fun ChapterTextLayout.wordAt(offset: Int): TextRange {
    val span = offsets.spans.lastOrNull { it.numberStart <= offset } ?: return TextRange(offset)
    val placed = placed(offset)
    return when {
        offset < span.textStart -> TextRange(span.numberStart, span.end)

        placed == null -> TextRange(offset)

        else -> {
            val word = placed.block.result.getWordBoundary(placed.local(offset))
            TextRange(
                (word.start + placed.shift).coerceIn(span.textStart, span.end),
                (word.end + placed.shift).coerceIn(span.textStart, span.end)
            )
        }
    }
}

/** What the free selection [range] paints; the last answer is kept while the range is the same. */
internal fun ChapterTextLayout.highlight(range: TextRange): SelectionHighlight {
    val cached = highlightCache
    if (cached != null && cached.first == range) return cached.second
    val paths = listOfNotNull(
        side?.let { PlacedBlock(it, 0).pathOf(range) },
        rest?.let { PlacedBlock(it, offsets.restStart).pathOf(range) }
    )
    val textStart = offsets.spans.firstOrNull()?.textStart
    val coversInitial = textStart != null && range.min <= textStart && range.max > textStart
    val box = geometry?.takeIf { coversInitial }?.let { Rect(0f, 0f, it.floatW, it.floatH) }
    return SelectionHighlight(paths, box).also { highlightCache = range to it }
}

private fun PlacedBlock.pathOf(range: TextRange): Path? {
    val start = local(range.min)
    val end = local(range.max)
    return if (start < end) {
        block.result.getPathForRange(start, end).apply { translate(Offset(block.x, block.y)) }
    } else {
        null
    }
}

/** The rectangle around everything [range] paints. */
internal fun ChapterTextLayout.selectionBounds(range: TextRange): Rect = highlight(range).bounds

/**
 * Where a handle for the cursor at [offset] points: the bottom of its line. A start handle sits
 * in the later block where two meet, an end handle in the earlier one.
 */
internal fun ChapterTextLayout.handleAnchor(offset: Int, start: Boolean): Offset {
    val placed = placed(offset, earlier = !start) ?: return Offset.Zero
    val cursor = placed.block.result.getCursorRect(placed.local(offset))
    return Offset(placed.block.x + cursor.left, placed.block.y + cursor.bottom)
}

/** The centre of the character at [offset], for tests that touch the text. */
internal fun ChapterTextLayout.centerOf(offset: Int): Offset? {
    val placed = placed(offset) ?: return null
    val local = placed.local(offset).coerceAtMost((placed.length - 1).coerceAtLeast(0))
    val box = placed.block.result.getBoundingBox(local)
    return Offset(placed.block.x + box.center.x, placed.block.y + box.center.y)
}
