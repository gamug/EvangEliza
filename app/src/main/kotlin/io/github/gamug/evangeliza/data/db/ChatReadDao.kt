package io.github.gamug.evangeliza.data.db

import androidx.room.Dao
import androidx.room.Query
import io.github.gamug.evangeliza.data.db.entities.ConversationEntity
import io.github.gamug.evangeliza.data.db.entities.MessageEntity
import io.github.gamug.evangeliza.data.db.entities.MessageVerseEntity

/** Reads the `conversation`, `message` and `message_verse` rows (adr-025). */
@Dao
interface ChatReadDao {
    @Query("SELECT * FROM conversation ORDER BY updated_at DESC, id DESC")
    suspend fun conversations(): List<ConversationEntity>

    @Query("SELECT * FROM conversation WHERE id = :id")
    suspend fun conversation(id: Long): ConversationEntity?

    @Query("SELECT * FROM message WHERE conversation_id = :id ORDER BY position")
    suspend fun messages(id: Long): List<MessageEntity>

    @Query(
        "SELECT message_verse.* FROM message_verse " +
            "JOIN message ON message.id = message_verse.message_id " +
            "WHERE message.conversation_id = :id"
    )
    suspend fun verses(id: Long): List<MessageVerseEntity>

    @Query("SELECT COUNT(*) FROM conversation")
    suspend fun count(): Int

    @Query("SELECT EXISTS(SELECT 1 FROM conversation WHERE id = :id)")
    suspend fun exists(id: Long): Boolean
}
