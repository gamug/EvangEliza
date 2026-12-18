package io.github.gamug.evangeliza.data.annotations

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.data.db.EvangelizaDatabase
import io.github.gamug.evangeliza.data.db.entities.BookmarkEntity
import io.github.gamug.evangeliza.data.db.limitedQuery
import io.github.gamug.evangeliza.domain.annotations.BookmarkRepository
import io.github.gamug.evangeliza.domain.annotations.StoredBookmark
import io.github.gamug.evangeliza.domain.reading.ChapterRef

/** Data layer: [BookmarkRepository] over Room. */
class RoomBookmarkRepository(private val database: EvangelizaDatabase) : BookmarkRepository {
    private val dao = database.bookmarkDao()

    override suspend fun inChapter(ref: ChapterRef): Set<VerseId> = limitedQuery {
        val (from, until) = chapterBounds(ref)
        dao.inChapter(from, until).mapNotNull(::verseIdOrNull).toSet()
    }

    override suspend fun add(ids: Collection<VerseId>, at: Long) {
        database.writeAtomically {
            dao.insertMissing(ids.map { BookmarkEntity(it.toString(), at) })
        }
    }

    override suspend fun remove(ids: Collection<VerseId>) {
        database.writeAtomically { dao.delete(ids.map { it.toString() }) }
    }

    override suspend fun all(): List<StoredBookmark> = limitedQuery {
        dao.all().mapNotNull { row ->
            verseIdOrNull(row.verseId)?.let { StoredBookmark(it, row.createdAt) }
        }
    }
}
