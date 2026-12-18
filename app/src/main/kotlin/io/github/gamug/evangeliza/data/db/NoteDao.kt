package io.github.gamug.evangeliza.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import io.github.gamug.evangeliza.data.db.entities.NoteEntity

/** The `note` rows. */
@Dao
interface NoteDao {
    @Insert
    suspend fun insert(note: NoteEntity): Long

    @Query(
        "SELECT id, first_verse_id, last_verse_id, updated_at FROM note " +
            "WHERE first_verse_id >= :from AND first_verse_id < :until ORDER BY id"
    )
    suspend fun inChapter(from: String, until: String): List<NoteHeaderRow>

    /** The linked highlight goes with the note (foreign key cascade). */
    @Query("DELETE FROM note WHERE id = :id")
    suspend fun delete(id: Long): Int
}
