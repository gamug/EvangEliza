package io.github.gamug.evangeliza.domain.reading

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.bible.BundledVersions
import io.github.gamug.evangeliza.domain.settings.ActiveVersion

/**
 * Domain layer: the version to read; the chosen one when it is stored, otherwise the first stored
 * one in catalog order, which starts with rvg_2004. A chosen code that is no longer stored falls
 * back silently, and the setting is not rewritten.
 */
class ResolveReadingVersion(
    private val repository: ReadingRepository,
    private val active: ActiveVersion
) {
    suspend operator fun invoke(): VersionInfo {
        val stored = repository.versions().associateBy { it.code }
        return active.current()?.let { stored[it] }
            ?: BundledVersions.all.firstNotNullOfOrNull { stored[it.code] }
            ?: throw DomainException(ErrorCode.DATA_DAMAGED, "no version is stored")
    }
}

/** Domain layer: the books of a version. */
class GetBooks(private val repository: ReadingRepository) {
    suspend operator fun invoke(version: VersionInfo): List<BookInfo> =
        repository.books(version.code)
}

/** Domain layer: the number of chapters of a book; null when the version does not have the book. */
class GetChapterCount(private val repository: ReadingRepository) {
    suspend operator fun invoke(version: VersionInfo, book: Int): Int? =
        repository.books(version.code).firstOrNull { it.number == book }?.chapterCount
}

/** Domain layer: the number of verses of a chapter. */
class GetVerseCount(private val repository: ReadingRepository) {
    suspend operator fun invoke(version: VersionInfo, ref: ChapterRef): Int =
        repository.verseCount(version.code, ref)
}

/** Domain layer: one chapter with its text; an absent or empty chapter is a `VALIDATION` failure. */
class GetChapter(private val repository: ReadingRepository) {
    suspend operator fun invoke(version: VersionInfo, ref: ChapterRef): Chapter {
        val book = repository.books(version.code)
            .firstOrNull { it.number == ref.book && ref.chapter <= it.chapterCount }
            ?: throw unavailable(ref)
        val verses = repository.verses(version.code, ref).ifEmpty { throw unavailable(ref) }
        return Chapter(version, book, ref.chapter, verses)
    }

    private fun unavailable(ref: ChapterRef) = DomainException(
        ErrorCode.VALIDATION,
        "chapter not available: ${ref.book}-${ref.chapter}"
    )
}

/**
 * Domain layer: says whether a requested passage is in a version, and what to offer when it is not.
 * A book or chapter number outside the valid range is a `VALIDATION` failure.
 */
class CheckPassage(private val repository: ReadingRepository) {
    suspend operator fun invoke(
        version: VersionInfo,
        book: Int,
        chapter: Int,
        verse: Int?
    ): PassageAvailability {
        val ref = try {
            ChapterRef(book, chapter)
        } catch (e: IllegalArgumentException) {
            throw DomainException(ErrorCode.VALIDATION, "not a passage: $book-$chapter", e)
        }
        val books = repository.books(version.code)
        val found = books.firstOrNull { it.number == book }
        return when {
            found == null -> PassageAvailability.BookMissing(
                requestedBook = book,
                requestedBookName = repository.bookNameElsewhere(version.code, book),
                requestedChapter = chapter,
                availableBooks = books
            )

            chapter > found.chapterCount -> PassageAvailability.ChapterMissing(found, chapter)

            else -> PassageAvailability.Available(ref, existingVerse(version.code, ref, verse))
        }
    }

    private suspend fun existingVerse(versionCode: String, ref: ChapterRef, verse: Int?): Int? =
        verse?.takeIf { it in 1..repository.verseCount(versionCode, ref) }
}

/** The name of [book] in a stored version other than [activeCode]; null when none has the book. */
internal suspend fun ReadingRepository.bookNameElsewhere(activeCode: String, book: Int): String? {
    val stored = versions().map { it.code }.toSet()
    return BundledVersions.all
        .filter { it.code != activeCode && it.code in stored }
        .firstNotNullOfOrNull { other ->
            books(other.code).firstOrNull { it.number == book }?.name
        }
}

/**
 * Domain layer: the chapter a reader opens on: the saved position when [version] holds it,
 * otherwise chapter 1 of its first book. A failed read gives the same fallback.
 */
class ResolveStartChapter(repository: ReadingRepository, private val progress: ReadingProgress) {
    private val checkPassage = CheckPassage(repository)

    suspend operator fun invoke(version: VersionInfo): ChapterRef =
        progress.lastPosition()?.let { availableRef(version, it) }
            ?: ChapterRef(version.coverage.books.first, chapter = 1)

    private suspend fun availableRef(version: VersionInfo, saved: ReadingPlace): ChapterRef? {
        val found = runCatching {
            checkPassage(version, saved.ref.book, saved.ref.chapter, verse = null)
        }.getOrElse { if (it is DomainException) return null else throw it }
        return (found as? PassageAvailability.Available)?.ref
    }

    /**
     * Where the reader lands on [place] in another [version]: the same chapter and verse when the
     * version holds them, a verse the chapter lacks becomes null, and a missing book or chapter, or
     * a failed read, gives chapter 1 of the first book.
     */
    suspend fun keep(version: VersionInfo, place: ReadingPlace): PassageAvailability.Available {
        val found = runCatching {
            checkPassage(version, place.ref.book, place.ref.chapter, place.verse)
        }.getOrElse { if (it is DomainException) null else throw it }
        return found as? PassageAvailability.Available
            ?: PassageAvailability.Available(ChapterRef(version.coverage.books.first, 1), null)
    }
}
