package io.github.gamug.evangeliza.ui.reader

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.annotations.HighlightColor
import io.github.gamug.evangeliza.ui.theme.EvangelizaColors

/** The name of the color as a menu label, such as "Amarillo". */
internal val HighlightColor.labelRes: Int
    @StringRes get() = when (this) {
        HighlightColor.YELLOW -> R.string.highlight_yellow
        HighlightColor.GREEN -> R.string.highlight_green
        HighlightColor.BLUE -> R.string.highlight_blue
        HighlightColor.PINK -> R.string.highlight_pink
    }

/** The name of the color inside a sentence, such as "amarillo". */
internal val HighlightColor.inlineRes: Int
    @StringRes get() = when (this) {
        HighlightColor.YELLOW -> R.string.highlight_yellow_inline
        HighlightColor.GREEN -> R.string.highlight_green_inline
        HighlightColor.BLUE -> R.string.highlight_blue_inline
        HighlightColor.PINK -> R.string.highlight_pink_inline
    }

/** The fill that [color] paints in the current theme. */
internal fun EvangelizaColors.of(color: HighlightColor): Color = when (color) {
    HighlightColor.YELLOW -> hlY
    HighlightColor.GREEN -> hlG
    HighlightColor.BLUE -> hlB
    HighlightColor.PINK -> hlP
}
