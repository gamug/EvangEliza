package io.github.gamug.evangeliza.ui.reader

import androidx.annotation.StringRes
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.annotations.HighlightColor

/** The name of the color as a menu label, such as "Amarillo". */
internal val HighlightColor.labelRes: Int
    @StringRes get() = when (this) {
        HighlightColor.YELLOW -> R.string.highlight_yellow
        HighlightColor.GREEN -> R.string.highlight_green
        HighlightColor.BLUE -> R.string.highlight_blue
        HighlightColor.PINK -> R.string.highlight_pink
    }
