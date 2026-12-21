package io.github.gamug.evangeliza.data.annotations

import io.github.gamug.evangeliza.data.db.EvangelizaDatabase
import io.github.gamug.evangeliza.data.db.limitedQuery
import io.github.gamug.evangeliza.domain.annotations.HighlightChanges
import io.github.gamug.evangeliza.domain.annotations.HighlightRepository
import io.github.gamug.evangeliza.domain.annotations.StoredHighlight
import io.github.gamug.evangeliza.domain.reading.ChapterRef

/** Data layer: [HighlightRepository] over Room. */
class RoomHighlightRepository(private val database: EvangelizaDatabase) : HighlightRepository {
    private val dao = database.highlightDao()

    override suspend fun inChapter(ref: ChapterRef): List<StoredHighlight> = limitedQuery {
        val (from, until) = chapterBounds(ref)
        dao.inChapter(from, until).mapNotNull(::toStored)
    }

    override suspend fun apply(changes: HighlightChanges) {
        if (changes.isEmpty) return
        database.writeAtomically {
            dao.delete(changes.deleteIds.toList())
            dao.update(changes.updates.map(::toEntity))
            dao.insert(changes.inserts.map(::toEntity))
        }
    }
}
