package io.github.gamug.evangeliza.data.reading

import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.data.db.EvangelizaDatabase
import io.github.gamug.evangeliza.data.db.entities.ReadingHistoryEntity
import io.github.gamug.evangeliza.data.db.limitedQuery
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.ReadingPlace
import io.github.gamug.evangeliza.domain.reading.ReadingProgressRepository
import io.github.gamug.evangeliza.domain.reading.ReadingVisit

/**
 * Data layer: [ReadingProgressRepository] over Room. A place is stored as a verse id; the whole
 * chapter is stored as verse 1 and reads back as null.
 */
class RoomReadingProgressRepository(private val database: EvangelizaDatabase) :
    ReadingProgressRepository {
    private val dao = database.readingProgressDao()

    override suspend fun lastPosition(): ReadingPlace? = limitedQuery {
        dao.position()?.let { row ->
            decode(row.versionCode, row.verseId) ?: throw damaged()
        }
    }

    override suspend fun record(visit: ReadingVisit, historyLimit: Int) {
        val place = visit.place
        val id = VerseId(place.ref.book, place.ref.chapter, place.verse ?: 1).toString()
        limitedQuery {
            database.useWriterConnection { connection ->
                connection.immediateTransaction {
                    dao.putPosition(place.versionCode, id, visit.visitedAt)
                    dao.deleteChapter("${place.ref.book}-${place.ref.chapter}-")
                    dao.insertVisit(ReadingHistoryEntity(0, place.versionCode, id, visit.visitedAt))
                    dao.trim(historyLimit)
                }
            }
        }
    }

    override suspend fun history(limit: Int): List<ReadingVisit> = limitedQuery {
        dao.history(limit).mapNotNull { row ->
            decode(row.versionCode, row.verseId)?.let { ReadingVisit(it, row.visitedAt) }
        }
    }

    // A row that is not a verse id (or names no valid chapter) cannot be shown; it is not an error.
    private fun decode(versionCode: String, verseId: String): ReadingPlace? = runCatching {
        val id = VerseId.parse(verseId)
        ReadingPlace(versionCode, ChapterRef(id.book, id.chapter), id.verse.takeIf { it > 1 })
    }.getOrNull()

    private fun damaged() = DomainException(ErrorCode.DATA_DAMAGED, "unreadable position row")
}
