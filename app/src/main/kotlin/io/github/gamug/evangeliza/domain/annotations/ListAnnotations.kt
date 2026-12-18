package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.reading.ReadingRepository

private const val TEXTS_PER_READ = 200

/**
 * Domain layer: the bookmarks and notes, newest first; a failed read is thrown as
 * `DomainException`. A bookmark shares the row of a note only when the note is exactly its verse.
 */
class ListAnnotations(
    private val bookmarks: BookmarkRepository,
    private val notes: NoteRepository,
    private val reading: ReadingRepository
) {
    suspend operator fun invoke(versionCode: String): List<AnnotationEntry> {
        val marks = bookmarks.all().associateBy { it.verse }
        val noted = notes.listed().map { note ->
            val mark = marks[note.verses.first]?.takeIf { note.verses.first == note.verses.last }
            AnnotationEntry(
                verses = note.verses,
                bookmarked = mark != null,
                noteId = note.id,
                snippet = Snippet.NoteText(note.snippet),
                changedAt = maxOf(note.updatedAt, mark?.createdAt ?: note.updatedAt)
            )
        }
        val merged = noted.filter { it.bookmarked }.map { it.verses.first }.toSet()
        val alone = bookmarkEntries(versionCode, marks.values.filterNot { it.verse in merged })
        return (noted + alone).sortedWith(
            compareByDescending<AnnotationEntry> { it.changedAt }
                .thenBy { it.verses.first }
                .thenBy { it.verses.last }
        )
    }

    private suspend fun bookmarkEntries(
        versionCode: String,
        marks: List<StoredBookmark>
    ): List<AnnotationEntry> {
        val texts = mutableMapOf<VerseId, String>()
        marks.map { it.verse }.chunked(TEXTS_PER_READ).forEach {
            texts.putAll(reading.verseTexts(versionCode, it))
        }
        return marks.map { mark ->
            AnnotationEntry(
                verses = VerseRange(mark.verse, mark.verse),
                bookmarked = true,
                noteId = null,
                snippet = texts[mark.verse]?.let { Snippet.VerseText(it) } ?: Snippet.NotInVersion,
                changedAt = mark.createdAt
            )
        }
    }
}
