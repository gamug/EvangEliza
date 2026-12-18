package io.github.gamug.evangeliza.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import io.github.gamug.evangeliza.data.db.entities.HighlightEntity

/** The `highlight` rows. */
@Dao
interface HighlightDao {
    @Query(
        "SELECT * FROM highlight WHERE first_verse_id >= :from AND first_verse_id < :until " +
            "ORDER BY updated_at, id"
    )
    suspend fun inChapter(from: String, until: String): List<HighlightEntity>

    @Insert
    suspend fun insert(rows: List<HighlightEntity>)

    @Update
    suspend fun update(rows: List<HighlightEntity>)

    @Query("DELETE FROM highlight WHERE id IN (:ids)")
    suspend fun delete(ids: List<Long>)

    @Query("DELETE FROM highlight WHERE note_id = :noteId")
    suspend fun deleteForNote(noteId: Long)
}
