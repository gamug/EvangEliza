package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.domain.reading.ReadingRepository
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import io.github.gamug.evangeliza.domain.reading.bookNameElsewhere

/**
 * Domain layer: one row of the list of bookmarks and notes with what the screen needs to name
 * it. [bookName] is null when no stored version has the book; [available] is false when the
 * active version lacks the book or the chapter.
 */
data class AnnotationListItem(
    val entry: AnnotationEntry,
    val bookName: String?,
    val available: Boolean
)

/** Domain layer: the bookmarks and notes, newest first, named in the active version (S-07). */
class GetAnnotationList(private val list: ListAnnotations, private val reading: ReadingRepository) {
    suspend operator fun invoke(version: VersionInfo): List<AnnotationListItem> {
        val entries = list(version.code)
        val books = reading.books(version.code).associateBy { it.number }
        val namesElsewhere = mutableMapOf<Int, String?>()
        return entries.map { entry ->
            val ref = entry.verses.ref
            val book = books[ref.book]
            val name = book?.name ?: namesElsewhere.getOrPut(ref.book) {
                reading.bookNameElsewhere(version.code, ref.book)
            }
            val available = book != null && ref.chapter <= book.chapterCount
            AnnotationListItem(entry, name, available)
        }
    }
}
