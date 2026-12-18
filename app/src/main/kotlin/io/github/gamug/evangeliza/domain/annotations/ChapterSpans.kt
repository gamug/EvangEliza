package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.ChapterRef

// How a selection is checked against the open chapter before it is written.

internal val Chapter.ref: ChapterRef get() = ChapterRef(book.number, number)

internal fun Chapter.textsByNumber(): Map<Int, String> = verses.associate { it.id.verse to it.text }

/**
 * The fingerprint of the words of [span]; null when the span is not of this chapter and version,
 * or does not select words that the chapter holds.
 */
internal fun Chapter.fingerprintOf(span: TextSpan): String? =
    if (span.versionCode == version.code && span.ref == ref) {
        TextFingerprint.of(textsByNumber(), span.start, span.end)
    } else {
        null
    }

/**
 * [span] without the verse it only touches at an edge: a start at the end of a verse moves to the
 * next one, and an end at the start of a verse to the one before. Null when no words are left.
 */
internal fun Chapter.trimmed(span: TextSpan): TextSpan? {
    val texts = textsByNumber()
    val run = canonical(TextRun(span.start, span.end), texts)
    if (run.isEmpty) return null
    return TextSpan(span.versionCode, span.ref, run.start, asStoredEnd(run.end, texts))
}

/** The number of verses that [span] touches, for the log. */
internal val TextSpan.verseCount: Int get() = end.verse - start.verse + 1
