package io.github.gamug.evangeliza.testing

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.bible.testamentOf
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.bible.BundledVersions
import io.github.gamug.evangeliza.domain.reading.BookInfo
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.ReadingRepository
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import io.github.gamug.evangeliza.domain.versions.InstalledVersion
import io.github.gamug.evangeliza.domain.versions.VersionIntegrity
import io.github.gamug.evangeliza.domain.versions.VersionRepository
import kotlinx.coroutines.delay

/** Test helper: one version held in memory. */
data class FakeVersion(
    val info: VersionInfo,
    val books: List<BookInfo>,
    val verses: Map<ChapterRef, List<Verse>>,
    val licenseNote: String = "Licencia inventada de ${info.code}."
)

/** Test helper: the catalog entry for [code] as a stored version. */
fun versionInfo(code: String): VersionInfo =
    BundledVersions.all.first { it.code == code }.let { VersionInfo(it.code, it.name, it.coverage) }

/** Test helper: a book with an invented or given name. */
fun bookInfo(number: Int, chapterCount: Int, name: String = "Libro $number"): BookInfo =
    BookInfo(number, name, testamentOf(number), chapterCount)

/** Test helper: a version whose every chapter has [versesPerChapter] invented verses. */
fun fakeVersion(code: String, books: List<BookInfo>, versesPerChapter: Int = 3): FakeVersion {
    val verses = books.flatMap { book ->
        (1..book.chapterCount).map { chapter ->
            ChapterRef(book.number, chapter) to (1..versesPerChapter).map { verse ->
                Verse(VerseId(book.number, chapter, verse), "$VERSE_MARKER $verse")
            }
        }
    }
    return FakeVersion(versionInfo(code), books, verses.toMap())
}

/** Test helper: an in-memory reading and version repository; set [failWith] to make every call fail. */
class FakeReadingRepository(vararg versions: FakeVersion) :
    ReadingRepository,
    VersionRepository {
    private val stored = versions.associateBy { it.info.code }
    var failWith: DomainException? = null

    /** A pause before each answer, in milliseconds, to fake a slow read; 0 answers at once. */
    var delayMillis = 0L

    /** The number of calls made, failed ones included. */
    var calls = 0
        private set

    override suspend fun versions(): List<VersionInfo> = answer { stored.values.map { it.info } }

    override suspend fun installed(): List<InstalledVersion> = answer {
        stored.values.map { InstalledVersion(it.info, it.licenseNote) }
    }

    /** The codes whose stored data one verse short of the import record. */
    val damaged = mutableSetOf<String>()

    override suspend fun integrity(code: String): VersionIntegrity? = answer {
        stored[code]?.let { version ->
            val recorded = version.verses.values.sumOf { it.size }
            VersionIntegrity(
                coverage = version.info.coverage,
                recordedVerseCount = recorded,
                storedVerseCount = if (code in damaged) recorded - 1 else recorded,
                bookNumbers = if (version.books.isEmpty()) {
                    emptyList()
                } else {
                    version.info.coverage.books.toList()
                }
            )
        }
    }

    override suspend fun books(versionCode: String): List<BookInfo> = answer {
        stored[versionCode]?.books.orEmpty().sortedBy { it.number }
    }

    override suspend fun verses(versionCode: String, ref: ChapterRef): List<Verse> = answer {
        stored[versionCode]?.verses?.get(ref).orEmpty()
    }

    override suspend fun verseCount(versionCode: String, ref: ChapterRef): Int = answer {
        stored[versionCode]?.verses?.get(ref).orEmpty().size
    }

    override suspend fun verseTexts(
        versionCode: String,
        ids: Collection<VerseId>
    ): Map<VerseId, String> = answer {
        val held = stored[versionCode]?.verses.orEmpty().values.flatten().associate {
            it.id to
                it.text
        }
        ids.mapNotNull { id -> held[id]?.let { id to it } }.toMap()
    }

    private suspend fun <T> answer(block: () -> T): T {
        calls++
        if (delayMillis > 0) delay(delayMillis)
        failWith?.let { throw it }
        return block()
    }
}
