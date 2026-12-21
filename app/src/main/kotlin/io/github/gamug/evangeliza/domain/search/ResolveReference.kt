package io.github.gamug.evangeliza.domain.search

import io.github.gamug.evangeliza.core.reference.BookNameIndex
import io.github.gamug.evangeliza.core.reference.ParsedReference
import io.github.gamug.evangeliza.core.reference.ReferenceParser
import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.reading.BookInfo
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.ReadingRepository
import io.github.gamug.evangeliza.domain.warn
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.cancellation.CancellationException

private const val TAG = "ResolveReference"
private const val SINGLE_CHAPTER = 1

/** Domain layer: what a query is when read as a Bible reference (FR-016). */
sealed interface ReferenceMatch {
    /** The query is not a reference, so the caller searches for text. */
    data object NotAReference : ReferenceMatch

    /** A passage of the version that can be opened; [ref] is checked against the version's chapters and verses. */
    data class Passage(val versionCode: String, val ref: ParsedReference) : ReferenceMatch

    /** The book is named but the version does not hold it. */
    data class BookNotInVersion(val book: Int, val chapter: Int) : ReferenceMatch

    /** The book is in the version but the chapter or verses are not. */
    data class OutOfRange(val book: Int, val chapter: Int) : ReferenceMatch
}

/** The books a version holds and the index that names them; read once per version. */
private class VersionBooks(val byNumber: Map<Int, BookInfo>, val index: BookNameIndex)

/**
 * Domain layer (FR-016, AC-FR016-01): reads a query as a reference such as "Juan 3:16" and checks it against the
 * chosen version. Never throws; a failed read counts as not a reference, so the caller can still search for text.
 */
class ResolveReference(private val reading: ReadingRepository, private val logger: AppLogger) {
    private val cache = ConcurrentHashMap<String, VersionBooks>()

    suspend operator fun invoke(query: String, versionCode: String): ReferenceMatch = try {
        val books = booksOf(versionCode)
        val parsed = ReferenceParser(books.index).parse(query)
        if (parsed == null) ReferenceMatch.NotAReference else resolve(versionCode, books, parsed)
    } catch (e: CancellationException) {
        throw e
    } catch (e: DomainException) {
        logger.warn(TAG, "reading the books failed", mapOf("code" to e.code.name), e)
        ReferenceMatch.NotAReference
    }

    private suspend fun booksOf(versionCode: String): VersionBooks {
        cache[versionCode]?.let { return it }
        val books = reading.books(versionCode)
        val index = BookNameIndex.build(books.map { it.number to it.name })
        return VersionBooks(books.associateBy { it.number }, index).also { cache[versionCode] = it }
    }

    private suspend fun resolve(
        versionCode: String,
        books: VersionBooks,
        parsed: ParsedReference
    ): ReferenceMatch {
        val book = books.byNumber[parsed.book]
            ?: return ReferenceMatch.BookNotInVersion(parsed.book, parsed.chapter)
        val ref = withVerseOfSingleChapterBook(book, parsed)
        val inRange = chaptersFit(book, ref) && versesFit(versionCode, ref)
        return if (inRange) {
            ReferenceMatch.Passage(versionCode, ref)
        } else {
            ReferenceMatch.OutOfRange(ref.book, ref.chapter)
        }
    }

    /** In a book of one chapter a lone number above 1 is a verse: "Judas 5" is Judas 1:5. */
    private fun withVerseOfSingleChapterBook(
        book: BookInfo,
        ref: ParsedReference
    ): ParsedReference = if (book.chapterCount == SINGLE_CHAPTER && ref.verseStart == null &&
        ref.chapter > SINGLE_CHAPTER
    ) {
        ParsedReference(ref.book, SINGLE_CHAPTER, ref.chapter, null, ref.chapterEnd)
    } else {
        ref
    }

    private fun chaptersFit(book: BookInfo, ref: ParsedReference): Boolean {
        val last = ref.chapterEnd ?: ref.chapter
        return ref.chapter <= book.chapterCount && last <= book.chapterCount && last >= ref.chapter
    }

    private suspend fun versesFit(versionCode: String, ref: ParsedReference): Boolean {
        val start = ref.verseStart ?: return endsAfterStart(ref) && ref.verseEnd == null
        val lastChapter = ref.chapterEnd ?: ref.chapter
        val startCount = reading.verseCount(versionCode, ChapterRef(ref.book, ref.chapter))
        val endCount =
            if (lastChapter == ref.chapter) {
                startCount
            } else {
                reading.verseCount(versionCode, ChapterRef(ref.book, lastChapter))
            }
        return start <= startCount && (ref.verseEnd ?: 0) <= endCount && endsAfterStart(ref)
    }

    /** The end of a range comes after its start: by verse in the same chapter, otherwise by chapter. */
    private fun endsAfterStart(ref: ParsedReference): Boolean {
        val lastChapter = ref.chapterEnd
        val verseStart = ref.verseStart ?: 0
        val verseEnd = ref.verseEnd
        return when {
            lastChapter == null -> verseEnd == null || verseEnd > verseStart
            lastChapter == ref.chapter -> verseEnd != null && verseEnd > verseStart
            else -> lastChapter > ref.chapter
        }
    }
}
