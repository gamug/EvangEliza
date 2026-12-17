package io.github.gamug.evangeliza.ui.reader

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope

/** The pieces a free selection paints: one path per block, and the decorative initial's box. */
internal class SelectionHighlight(val paths: List<Path>, val initialBox: Rect?) {
    /** The smallest rectangle around everything painted; zero when nothing is. */
    val bounds: Rect = (paths.map { it.getBounds() } + listOfNotNull(initialBox))
        .reduceOrNull { all, next ->
            Rect(
                left = minOf(all.left, next.left),
                top = minOf(all.top, next.top),
                right = maxOf(all.right, next.right),
                bottom = maxOf(all.bottom, next.bottom)
            )
        } ?: Rect.Zero
}

internal fun DrawScope.drawHighlight(highlight: SelectionHighlight, color: Color) {
    highlight.paths.forEach { drawPath(it, color) }
    highlight.initialBox?.let { drawRect(color, topLeft = it.topLeft, size = it.size) }
}
