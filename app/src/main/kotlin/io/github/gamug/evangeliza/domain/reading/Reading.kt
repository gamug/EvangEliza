package io.github.gamug.evangeliza.domain.reading

import io.github.gamug.evangeliza.core.bible.Testament
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.bible.Coverage

private const val FIRST_BOOK = 1
private const val LAST_BOOK = 66

/** Domain layer: a stored version that can be read. */
data class VersionInfo(val code: String, val name: String, val coverage: Coverage)

/** Domain layer: one book as a version names it. */
data class BookInfo(
    val number: Int,
    val name: String,
    val testament: Testament,
    val chapterCount: Int
)

/** Domain layer: the position of a chapter, whether or not a version holds it. */
data class ChapterRef(val book: Int, val chapter: Int) {
    init {
        require(book in FIRST_BOOK..LAST_BOOK) { "book out of range: $book" }
        require(chapter >= 1) { "chapter out of range: $chapter" }
    }
}

/** Domain layer: one verse to show; [text] is verbatim. */
data class Verse(val id: VerseId, val text: String)

/** Domain layer: a chapter of one version. Previous and next stay inside its book. */
data class Chapter(
    val version: VersionInfo,
    val book: BookInfo,
    val number: Int,
    val verses: List<Verse>
) {
    val hasPrevious: Boolean get() = number > 1
    val hasNext: Boolean get() = number < book.chapterCount
}

/** Domain layer: whether a requested passage can be opened in a version. */
sealed interface PassageAvailability {
    /** [verse] is null when the whole chapter is meant or the requested verse does not exist. */
    data class Available(val ref: ChapterRef, val verse: Int?) : PassageAvailability

    /** [requestedBookName] comes from another stored version; null when no version has the book. */
    data class BookMissing(
        val requestedBook: Int,
        val requestedBookName: String?,
        val requestedChapter: Int,
        val availableBooks: List<BookInfo>
    ) : PassageAvailability

    data class ChapterMissing(val book: BookInfo, val requestedChapter: Int) : PassageAvailability
}
