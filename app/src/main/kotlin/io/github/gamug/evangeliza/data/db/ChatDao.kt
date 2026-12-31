package io.github.gamug.evangeliza.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import io.github.gamug.evangeliza.data.db.entities.ConversationEntity
import io.github.gamug.evangeliza.data.db.entities.MessageEntity
import io.github.gamug.evangeliza.data.db.entities.MessageVerseEntity

/** Writes the `conversation`, `message` and `message_verse` rows (adr-025). */
@Dao
interface ChatDao {
    @Insert
    suspend fun insertConversation(conversation: ConversationEntity): Long

    @Insert
    suspend fun insertMessage(message: MessageEntity): Long

    // A verse cited twice is one row; the repeat stays in the text of the answer.
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertVerses(verses: List<MessageVerseEntity>)

    /** Zero when the chat does not exist. */
    @Query("UPDATE conversation SET mode = :mode, updated_at = :at WHERE id = :id")
    suspend fun touch(id: Long, mode: String, at: Long): Int

    @Query("UPDATE conversation SET title = :title WHERE id = :id")
    suspend fun rename(id: Long, title: String): Int

    /** The messages and their verses go with the chat (foreign key cascade). */
    @Query("DELETE FROM conversation WHERE id = :id")
    suspend fun delete(id: Long): Int

    @Query("DELETE FROM conversation")
    suspend fun deleteAll(): Int
}
