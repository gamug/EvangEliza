package io.github.gamug.evangeliza.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "message",
    indices = [Index(value = ["conversation_id", "position"], unique = true)],
    foreignKeys = [
        ForeignKey(
            entity = ConversationEntity::class,
            parentColumns = ["id"],
            childColumns = ["conversation_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long,
    @ColumnInfo(name = "conversation_id")
    val conversationId: Long,
    @ColumnInfo(name = "position")
    val position: Int,
    @ColumnInfo(name = "role")
    val role: String,
    @ColumnInfo(name = "content")
    val content: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    // The Bible version of a reply, null for a question (adr-025).
    @ColumnInfo(name = "version_code")
    val versionCode: String? = null,
    // The provider cut the answer or the result list reached its maximum (adr-025).
    @ColumnInfo(name = "truncated", defaultValue = "0")
    val truncated: Boolean = false
)
