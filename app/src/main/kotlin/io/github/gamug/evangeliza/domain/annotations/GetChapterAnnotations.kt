package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.ChapterRef

/** Domain layer: the marks of a chapter; a failed read is thrown as `DomainException`. */
class GetChapterAnnotations(
    private val bookmarks: BookmarkRepository,
    private val highlights: HighlightRepository,
    private val notes: NoteRepository
) {
    suspend operator fun invoke(chapter: Chapter): ChapterAnnotations {
        val ref = ChapterRef(chapter.book.number, chapter.number)
        val stored = StoredAnnotations(
            bookmarks.inChapter(ref),
            highlights.inChapter(ref),
            notes.inChapter(ref)
        )
        return resolveChapter(chapter, stored)
    }
}
