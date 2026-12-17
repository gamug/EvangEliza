package io.github.gamug.evangeliza.ui.reader

import kotlin.math.ceil

// The CSS box of `.dropcap` (docs/design/reader.html), as multiples of the initial's font size.
private const val PAD_TOP_EM = 0.06f
private const val PAD_END_EM = 0.09f
private const val BOX_HEIGHT_EM = 0.78f

// Below this room beside the initial (in body font sizes) the text goes under it.
private const val MIN_SIDE_EM = 4f
private const val ROUNDING_SLACK = 1e-3f

/** The space the initial takes at the start of the paragraph, in pixels. */
data class DropCapGeometry(
    val floatW: Float,
    val floatH: Float,
    val padTop: Float,
    /** The lines set beside the initial; 0 when there is no room and the text goes under it. */
    val wrapLines: Int
) {
    /**
     * Where to draw an initial measured [height] pixels tall. CSS centres its glyphs in the line
     * box, which is shorter than the font, so the measured text starts above that box.
     */
    fun initialTop(height: Float): Float = padTop + (floatH - padTop - height) / 2
}

fun dropCapGeometry(
    initialWidthPx: Float,
    initialFontPx: Float,
    bodyFontPx: Float,
    lineHeightMultiplier: Float,
    maxWidthPx: Float
): DropCapGeometry {
    val padTop = PAD_TOP_EM * initialFontPx
    val floatW = initialWidthPx + PAD_END_EM * initialFontPx
    val floatH = padTop + BOX_HEIGHT_EM * initialFontPx
    val wrapLines = if (maxWidthPx - floatW < MIN_SIDE_EM * bodyFontPx) {
        0
    } else {
        ceil(floatH / (bodyFontPx * lineHeightMultiplier) - ROUNDING_SLACK).toInt()
    }
    return DropCapGeometry(floatW, floatH, padTop, wrapLines)
}
