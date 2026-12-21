package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.core.bible.Testament
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.reading.BookInfo
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.testing.versionInfo

/** Invented verses of chapter 1 of book 1, by verse number. */
internal val TEXTS = mapOf(
    1 to "Palabras inventadas uno",
    2 to "Palabras inventadas dos",
    3 to "Palabras inventadas tres"
)

internal val REF = ChapterRef(1, 1)

internal fun len(verse: Int) = TEXTS.getValue(verse).length

internal fun verseId(verse: Int) = VerseId(1, 1, verse)

internal fun range(first: Int, last: Int = first) = VerseRange(verseId(first), verseId(last))

internal fun point(verse: Int, offset: Int) = TextPoint(verse, offset)

internal fun span(start: TextPoint, end: TextPoint, version: String = "rvg_2004") =
    TextSpan(version, REF, start, end)

internal fun words(start: TextPoint, end: TextPoint, version: String = "rvg_2004") =
    ExactWords(version, start, end, requireNotNull(TextFingerprint.of(TEXTS, start, end)))

internal fun highlight(
    id: Long,
    start: TextPoint,
    end: TextPoint,
    color: HighlightColor = HighlightColor.YELLOW,
    version: String = "rvg_2004"
) = StoredHighlight(
    id,
    HighlightDraft(range(start.verse, end.verse), words(start, end, version), color, null),
    Stamps(id, id)
)

/** The highlight as the one that note [noteId] created. */
internal fun StoredHighlight.ofNote(noteId: Long) = copy(draft = draft.copy(noteId = noteId))

internal fun StoredHighlight.at(time: Long) = copy(stamps = Stamps(time, time))

internal fun chapter(version: String = "rvg_2004", texts: Map<Int, String> = TEXTS) = Chapter(
    versionInfo(version),
    BookInfo(1, "Libro 1", Testament.OLD, 1),
    1,
    texts.map { (verse, text) -> Verse(verseId(verse), text) }
)
