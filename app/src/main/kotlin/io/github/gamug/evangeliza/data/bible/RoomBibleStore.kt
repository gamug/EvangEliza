package io.github.gamug.evangeliza.data.bible

import android.database.sqlite.SQLiteConstraintException
import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import io.github.gamug.evangeliza.data.db.EvangelizaDatabase
import io.github.gamug.evangeliza.data.db.entities.BibleBookEntity
import io.github.gamug.evangeliza.data.db.entities.BibleVersionEntity
import io.github.gamug.evangeliza.data.db.entities.VerseEntity
import io.github.gamug.evangeliza.data.db.limitedQuery
import io.github.gamug.evangeliza.data.db.mappedSqlite
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.bible.BibleStore
import io.github.gamug.evangeliza.domain.bible.BookRecord
import io.github.gamug.evangeliza.domain.bible.VerseRecord
import io.github.gamug.evangeliza.domain.bible.VersionRecord
import io.github.gamug.evangeliza.domain.bible.VersionWriter

/**
 * Data layer: [BibleStore] over Room. SQLite failures leave as [DomainException].
 *
 * Android cannot roll back a commit that fails, so a commit that fails for a reason that is not checked before it
 * (a busy database, for example) can block later transactions until the process restarts.
 */
class RoomBibleStore(private val database: EvangelizaDatabase) : BibleStore {
    private val dao = database.bibleDao()

    override suspend fun versionStates(): Map<String, Int> = limitedQuery {
        dao.versionStates().associate { it.code to it.normalizationVersion }
    }

    override suspend fun replaceVersion(
        code: String,
        write: suspend VersionWriter.() -> VersionRecord
    ) {
        mappedSqlite {
            database.useWriterConnection { connection ->
                connection.immediateTransaction {
                    dao.deleteVersion(code)
                    val record = Writer(code).write()
                    dao.insertVersion(record.toEntity())
                    // A commit that fails on a deferred foreign key leaves the SQLite transaction open and Android
                    // can no longer roll it back. Checking here, before the commit, rolls back the normal way.
                    val broken = usePrepared("PRAGMA foreign_key_check") { it.step() }
                    if (broken) throw SQLiteConstraintException("foreign key check failed")
                }
            }
        }
    }

    override suspend fun finalizeImport() {
        limitedQuery {
            database.useWriterConnection { connection ->
                connection.usePrepared("PRAGMA optimize") { it.step() }
            }
        }
    }

    private inner class Writer(private val code: String) : VersionWriter {
        override suspend fun addVerses(verses: List<VerseRecord>) {
            dao.insertVerses(verses.map { it.toEntity(code) })
        }

        override suspend fun addBooks(books: List<BookRecord>) {
            dao.insertBooks(books.map { it.toEntity(code) })
        }
    }
}

private fun VerseRecord.toEntity(code: String) = VerseEntity(
    versionCode = code,
    book = id.book,
    chapter = id.chapter,
    verse = id.verse,
    verseId = id.toString(),
    text = text,
    normalizedText = normalizedText
)

private fun BookRecord.toEntity(code: String) =
    BibleBookEntity(code, number, name, testament.code, chapterCount)

private fun VersionRecord.toEntity() = BibleVersionEntity(
    code = code,
    name = name,
    coverage = coverage.code,
    licenseNote = licenseNote,
    normalizationVersion = normalizationVersion,
    verseCount = verseCount,
    sourceSha256 = sourceSha256,
    importedAt = importedAt
)
