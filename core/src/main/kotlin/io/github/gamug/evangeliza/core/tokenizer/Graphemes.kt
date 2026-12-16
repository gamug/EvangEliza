package io.github.gamug.evangeliza.core.tokenizer

private const val ZERO_WIDTH_NON_JOINER = 0x200C
private const val ZERO_WIDTH_JOINER = 0x200D
private const val SKIN_TONE_FIRST = 0x1F3FB
private const val SKIN_TONE_LAST = 0x1F3FF
private const val CARRIAGE_RETURN = 0x0D
private const val LINE_FEED = 0x0A

/**
 * Splits [text] into grapheme clusters the way the Precompiled normalizer needs them. This is a small
 * approximation of Unicode TR29, which the `unicode-segmentation` crate of the pinned tokenizer follows.
 * A code point of category Mn, Me or Mc, U+200C, U+200D or an emoji skin-tone modifier joins the
 * cluster before it. CR LF is one cluster. Cc, Zl and Zp break on both sides. The Prepend and Hangul
 * rules and the emoji ZWJ sequence rule are left out: the result is checked against the oracle fixture.
 */
internal fun splitGraphemes(text: String): List<String> {
    val clusters = ArrayList<String>()
    var start = 0
    var previous = -1
    var index = 0
    while (index < text.length) {
        val codePoint = text.codePointAt(index)
        if (index > start && !joinsPrevious(previous, codePoint)) {
            clusters.add(text.substring(start, index))
            start = index
        }
        previous = codePoint
        index += Character.charCount(codePoint)
    }
    if (start < text.length) clusters.add(text.substring(start))
    return clusters
}

private fun joinsPrevious(previous: Int, codePoint: Int): Boolean {
    if (breaksAround(previous)) return previous == CARRIAGE_RETURN && codePoint == LINE_FEED
    return !breaksAround(codePoint) && isExtender(codePoint)
}

private fun breaksAround(codePoint: Int): Boolean = when (Character.getType(codePoint).toByte()) {
    Character.CONTROL, Character.LINE_SEPARATOR, Character.PARAGRAPH_SEPARATOR -> true
    else -> false
}

private fun isExtender(codePoint: Int): Boolean = when (Character.getType(codePoint).toByte()) {
    Character.NON_SPACING_MARK, Character.ENCLOSING_MARK, Character.COMBINING_SPACING_MARK -> true

    else ->
        codePoint == ZERO_WIDTH_NON_JOINER || codePoint == ZERO_WIDTH_JOINER ||
            codePoint in SKIN_TONE_FIRST..SKIN_TONE_LAST
}
