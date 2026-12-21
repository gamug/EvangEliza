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

    @Query("UPDATE note SET body = :body, updated_at = :at WHERE id = :id")
    suspend fun updateBody(id: Long, body: String, at: Long): Int

    @Query("SELECT * FROM note WHERE id = :id")
    suspend fun byId(id: Long): NoteEntity?

    /** Newest first; only the start of each body is read. */
    @Query(
        "SELECT id, first_verse_id, last_verse_id, substr(body, 1, 280) AS snippet, updated_at " +
            "FROM note ORDER BY updated_at DESC, id DESC"
    )
    suspend fun listed(): List<NoteListRow>

    /** The linked highlight goes with the note (foreign key cascade). */
    @Query("DELETE FROM note WHERE id = :id")
    suspend fun delete(id: Long): Int
}
