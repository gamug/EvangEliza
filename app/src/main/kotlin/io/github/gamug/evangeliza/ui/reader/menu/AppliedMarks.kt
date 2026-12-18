package io.github.gamug.evangeliza.ui.reader.menu

import io.github.gamug.evangeliza.domain.annotations.ChapterAnnotations

/**
 * The applied states over the verses of [target]: a bookmark only when every verse has one; a
 * color only when every verse has a highlight piece and all pieces share one color; any highlight
 * when some verse has a piece; and the note whose verses are exactly the target's, for a
 * contiguous target.
 */
internal fun appliedMarks(marks: ChapterAnnotations?, target: MenuTarget): AppliedMarks {
    if (marks == null) return AppliedMarks.NONE
    val verses = target.verses.map { marks.of(it) }
    val pieces = verses.map { it.highlights }
    val colors = pieces.flatten().map { it.color }.toSet()
    val note = if (target.isContiguous) {
        marks.notes.firstOrNull { it.verses.numbers == target.first..target.last }
    } else {
        null
    }
    return AppliedMarks(
        bookmarked = verses.all { it.bookmarked },
        color = colors.singleOrNull()?.takeIf { pieces.all { piece -> piece.isNotEmpty() } },
        anyHighlight = pieces.any { it.isNotEmpty() },
        note = note
    )
}
