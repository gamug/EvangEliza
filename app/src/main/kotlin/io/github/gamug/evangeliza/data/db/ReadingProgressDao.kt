package io.github.gamug.evangeliza.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import io.github.gamug.evangeliza.data.db.entities.ReadingHistoryEntity
import io.github.gamug.evangeliza.data.db.entities.ReadingPositionEntity

/** The `reading_position` row (slot 0) and the `reading_history` rows. */
@Dao
interface ReadingProgressDao {
    @Query("SELECT * FROM reading_position WHERE slot = 0")
    suspend fun position(): ReadingPositionEntity?

    @Query(
        "INSERT OR REPLACE INTO reading_position(slot, version_code, verse_id, updated_at) " +
            "VALUES(0, :versionCode, :verseId, :updatedAt)"
    )
    suspend fun putPosition(versionCode: String, verseId: String, updatedAt: Long)

    /** [chapterPrefix] is `book-chapter-`, so `1-1-` matches Genesis 1 and never Genesis 10. */
    @Query("DELETE FROM reading_history WHERE verse_id LIKE :chapterPrefix || '%'")
    suspend fun deleteChapter(chapterPrefix: String)

    @Insert
    suspend fun insertVisit(visit: ReadingHistoryEntity)

    /** Keeps the newest [limit] rows, the highest id winning a tie. */
    @Query(
        "DELETE FROM reading_history WHERE id NOT IN " +
            "(SELECT id FROM reading_history ORDER BY visited_at DESC, id DESC LIMIT :limit)"
    )
    suspend fun trim(limit: Int)

    @Query("SELECT * FROM reading_history ORDER BY visited_at DESC, id DESC LIMIT :limit")
    suspend fun history(limit: Int): List<ReadingHistoryEntity>
}
