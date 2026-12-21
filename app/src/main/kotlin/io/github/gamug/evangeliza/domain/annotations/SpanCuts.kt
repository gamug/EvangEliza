package io.github.gamug.evangeliza.domain.annotations

// The arithmetic of highlight runs (adr-017). `texts` maps verse numbers to verbatim text.

/** The end of a verse and the start of the next one are the same place: the latter is used. */
internal fun canonical(point: TextPoint, texts: Map<Int, String>): TextPoint {
    val atEnd = point.offset == texts[point.verse]?.length
    return if (atEnd && texts.containsKey(point.verse + 1)) {
        TextPoint(point.verse + 1, 0)
    } else {
        point
    }
}

internal fun canonical(run: TextRun, texts: Map<Int, String>): TextRun =
    TextRun(canonical(run.start, texts), canonical(run.end, texts))

/** An end at the start of a verse is stored as the end of the verse before it. */
internal fun asStoredEnd(point: TextPoint, texts: Map<Int, String>): TextPoint {
    val previous = texts[point.verse - 1]
    return if (point.offset == 0 && previous != null) {
        TextPoint(point.verse - 1, previous.length)
    } else {
        point
    }
}

/** True when the two runs share at least one character. */
internal fun overlaps(one: TextRun, other: TextRun): Boolean =
    one.start < other.end && other.start < one.end

/** True when the two runs overlap or are next to each other. */
internal fun touches(one: TextRun, other: TextRun): Boolean =
    one.start <= other.end && other.start <= one.end

internal fun union(one: TextRun, other: TextRun): TextRun =
    TextRun(minOf(one.start, other.start), maxOf(one.end, other.end))

/** What is left of [run] before and after [cut]; a side with nothing left is null. */
internal fun charRemainders(run: TextRun, cut: TextRun): Pair<TextRun?, TextRun?> {
    val left = TextRun(run.start, minOf(run.end, cut.start))
    val right = TextRun(maxOf(run.start, cut.end), run.end)
    return left.takeUnless { it.isEmpty } to right.takeUnless { it.isEmpty }
}
