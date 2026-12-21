package io.github.gamug.evangeliza.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.github.gamug.evangeliza.data.db.entities.BookmarkEntity

/** The `bookmark` rows, one per verse. */
@Dao
interface BookmarkDao {
    /** Keeps the rows that already exist, with their creation time. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissing(rows: List<BookmarkEntity>)

    @Query("SELECT verse_id FROM bookmark WHERE verse_id >= :from AND verse_id < :until")
    suspend fun inChapter(from: String, until: String): List<String>

    @Query("DELETE FROM bookmark WHERE verse_id IN (:ids)")
    suspend fun delete(ids: List<String>)

    @Query("SELECT * FROM bookmark ORDER BY created_at DESC, verse_id")
    suspend fun all(): List<BookmarkEntity>
}
