package io.github.gamug.evangeliza.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey

/** The verses sent with a question, used to re-verify citations (FR-019). */
@Entity(
    tableName = "message_verse",
    primaryKeys = ["message_id", "verse_id"],
    foreignKeys = [
        ForeignKey(
            entity = MessageEntity::class,
            parentColumns = ["id"],
            childColumns = ["message_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class MessageVerseEntity(
    @ColumnInfo(name = "message_id")
    val messageId: Long,
    @ColumnInfo(name = "verse_id")
    val verseId: String,
    @ColumnInfo(name = "version_code")
    val versionCode: String
)
