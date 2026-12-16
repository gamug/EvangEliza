package io.github.gamug.evangeliza.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "highlight")
data class HighlightEntity(
    @PrimaryKey
    @ColumnInfo(name = "verse_id")
    val verseId: String,
    @ColumnInfo(name = "color")
    val color: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)
