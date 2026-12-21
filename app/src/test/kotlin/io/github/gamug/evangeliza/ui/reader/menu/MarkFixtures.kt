package io.github.gamug.evangeliza.ui.reader.menu

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.annotations.ChapterAnnotations
import io.github.gamug.evangeliza.domain.annotations.HighlightColor
import io.github.gamug.evangeliza.domain.annotations.HighlightPiece
import io.github.gamug.evangeliza.domain.annotations.NoteHeader
import io.github.gamug.evangeliza.domain.annotations.TextPoint
import io.github.gamug.evangeliza.domain.annotations.TextSpan
import io.github.gamug.evangeliza.domain.annotations.VerseAnnotations
import io.github.gamug.evangeliza.domain.annotations.VerseRange
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.versionInfo

/** Test helper: an invented chapter 2 of book 1 with four verses. */
internal fun markChapter(): Chapter = Chapter(
    version = versionInfo("rvg_2004"),
    book = bookInfo(1, chapterCount = 3, name = "Libro inventado"),
    number = 2,
    verses = listOf(
        Verse(VerseId(1, 2, 1), "Primera frase falsa."),
        Verse(VerseId(1, 2, 2), "Segunda frase falsa."),
        Verse(VerseId(1, 2, 3), "Tercera frase falsa."),
        Verse(VerseId(1, 2, 4), "Cuarta frase falsa.")
    )
)

internal fun markSpan(chapter: Chapter = markChapter()): TextSpan = TextSpan(
    chapter.version.code,
    ChapterRef(1, 2),
    TextPoint(1, 0),
    TextPoint(1, 5)
)

internal fun piece(color: HighlightColor, id: Long = 1, start: Int = 0, end: Int = 5) =
    HighlightPiece(id, color, start, end, wholeVerse = false)

internal fun verseMarks(
    bookmarked: Boolean = false,
    highlights: List<HighlightPiece> = emptyList(),
    notes: List<Long> = emptyList()
) = VerseAnnotations(bookmarked, highlights, notes)

internal fun chapterMarks(
    verses: Map<Int, VerseAnnotations>,
    notes: List<NoteHeader> = emptyList()
) = ChapterAnnotations("rvg_2004", verses, notes, emptyList())

internal fun noteOver(id: Long, first: Int, last: Int) =
    NoteHeader(id, VerseRange(VerseId(1, 2, first), VerseId(1, 2, last)), updatedAt = 1)
