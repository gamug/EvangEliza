package io.github.gamug.evangeliza.domain.reading

import io.github.gamug.evangeliza.core.bible.VerseId

/**
 * Domain layer: one history row. [snippet] is the text of the place in the active version; null
 * means the version does not hold it. [bookName] comes from the active version or, when it lacks
 * the book, from another stored one; null when no stored version has it.
 */
data class HistoryEntry(
    val ref: ChapterRef,
    val verse: Int?,
    val bookName: String?,
    val visitedAt: Long,
    val snippet: String?
)

/** Domain layer: the reading history for a version, newest first (S-06, AC-FR005-02). */
class GetReadingHistory(
    private val repository: ReadingRepository,
    private val progress: ReadingProgress
) {
    suspend operator fun invoke(version: VersionInfo): List<HistoryEntry> {
        val visits = progress.history()
        val books = repository.books(version.code).associateBy { it.number }
        val available = visits.filter { it.place.ref.isIn(books) }
        // The first verse stands in for a verse the version lacks, so both are asked in one call.
        val ids = available.flatMap { listOf(it.place.shownVerse(), it.place.firstVerse()) }
        val texts = if (ids.isEmpty()) emptyMap() else repository.verseTexts(version.code, ids)
        val namesElsewhere = mutableMapOf<Int, String?>()
        return visits.map { visit ->
            val ref = visit.place.ref
            val snippet = if (visit in available) {
                texts[visit.place.shownVerse()] ?: texts[visit.place.firstVerse()]
            } else {
                null
            }
            val name = books[ref.book]?.name ?: namesElsewhere.getOrPut(ref.book) {
                repository.bookNameElsewhere(version.code, ref.book)
            }
            HistoryEntry(ref, visit.place.verse, name, visit.visitedAt, snippet)
        }
    }

    private fun ChapterRef.isIn(books: Map<Int, BookInfo>): Boolean =
        books[book]?.let { chapter <= it.chapterCount } == true

    private fun ReadingPlace.shownVerse() = VerseId(ref.book, ref.chapter, verse ?: 1)

    private fun ReadingPlace.firstVerse() = VerseId(ref.book, ref.chapter, 1)
}
