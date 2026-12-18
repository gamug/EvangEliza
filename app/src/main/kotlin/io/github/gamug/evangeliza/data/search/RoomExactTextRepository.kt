package io.github.gamug.evangeliza.data.search

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.data.db.EvangelizaDatabase
import io.github.gamug.evangeliza.data.db.limitedQuery
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.search.ExactTextRepository

/** Data layer: [ExactTextRepository] over Room; a scan of the normalized verse text. */
class RoomExactTextRepository(database: EvangelizaDatabase) : ExactTextRepository {
    private val dao = database.bibleDao()

    override suspend fun findVerses(
        versionCode: String,
        words: List<String>,
        limit: Int
    ): List<Verse> {
        val query = exactScanQuery(versionCode, words, limit)
        return limitedQuery {
            dao.exactScan(query).map { Verse(VerseId(it.book, it.chapter, it.verse), it.text) }
        }
    }
}
