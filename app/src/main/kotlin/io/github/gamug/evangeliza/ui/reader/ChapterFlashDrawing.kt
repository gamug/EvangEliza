package io.github.gamug.evangeliza.ui.reader

import androidx.compose.ui.graphics.drawscope.DrawScope
import io.github.gamug.evangeliza.ui.theme.EvangelizaColors

/** Paints the verse of [flash] with the selection color, as bright as the flash is now. */
internal fun DrawScope.drawFlash(
    layout: ChapterTextLayout,
    flash: VerseFlash,
    colors: EvangelizaColors
) {
    val alpha = flash.alpha().coerceIn(0f, 1f)
    layout.verseHighlights(setOf(flash.verse)).forEach {
        drawHighlight(it, colors.selection.copy(alpha = colors.selection.alpha * alpha))
    }
}
