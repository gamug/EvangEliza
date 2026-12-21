package io.github.gamug.evangeliza.data.reading

import io.github.gamug.evangeliza.core.bible.Testament
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.data.db.EvangelizaDatabase
import io.github.gamug.evangeliza.data.db.limitedQuery
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.bible.Coverage
import io.github.gamug.evangeliza.domain.reading.BookInfo
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.ReadingRepository
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.reading.VersionInfo

// Room binds at most 999 variables in a query; the history asks for 200 at most.
private const val MAX_IDS = 200

/** Data layer: [ReadingRepository] over Room. An unknown stored code is reported as damaged data. */
class RoomReadingRepository(database: EvangelizaDatabase) : ReadingRepository {
    private val dao = database.bibleDao()
    private val readingDao = database.readingDao()

    override suspend fun versions(): List<VersionInfo> = limitedQuery {
        readingDao.versions().map { row ->
            val coverage = Coverage.entries.firstOrNull { it.code == row.coverage }
                ?: throw damaged("coverage")
            VersionInfo(row.code, row.name, coverage)
        }
    }

    override suspend fun books(versionCode: String): List<BookInfo> = limitedQuery {
        dao.books(versionCode).map { row ->
            val testament = Testament.entries.firstOrNull { it.code == row.testament }
                ?: throw damaged("testament")
            BookInfo(row.bookNumber, row.name, testament, row.chapterCount)
        }
    }

    override suspend fun verses(versionCode: String, ref: ChapterRef): List<Verse> = limitedQuery {
        dao.chapter(versionCode, ref.book, ref.chapter).map { row ->
            Verse(VerseId(row.book, row.chapter, row.verse), row.text)
        }
    }

    override suspend fun verseCount(versionCode: String, ref: ChapterRef): Int = limitedQuery {
        readingDao.countChapterVerses(versionCode, ref.book, ref.chapter)
    }

    override suspend fun verseTexts(
        versionCode: String,
        ids: Collection<VerseId>
    ): Map<VerseId, String> = limitedQuery {
        ids.map { it.toString() }.distinct().chunked(MAX_IDS).flatMap {
            readingDao.verseTexts(versionCode, it)
        }.associate { VerseId.parse(it.verseId) to it.text }
    }

    private fun damaged(field: String) =
        DomainException(ErrorCode.DATA_DAMAGED, "unknown $field code")
}
