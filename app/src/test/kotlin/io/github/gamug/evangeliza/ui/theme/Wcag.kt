package io.github.gamug.evangeliza.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.pow

/** WCAG 2.x contrast ratio of two opaque colors. */
fun contrastRatio(a: Color, b: Color): Double {
    val first = relativeLuminance(a)
    val second = relativeLuminance(b)
    return (maxOf(first, second) + 0.05) / (minOf(first, second) + 0.05)
}

private fun relativeLuminance(color: Color): Double {
    val argb = color.toArgb()
    return 0.2126 * linearChannel(argb shr 16) +
        0.7152 * linearChannel(argb shr 8) +
        0.0722 * linearChannel(argb)
}

private fun linearChannel(shifted: Int): Double {
    val value = (shifted and 0xFF) / 255.0
    return if (value <= 0.03928) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
}
