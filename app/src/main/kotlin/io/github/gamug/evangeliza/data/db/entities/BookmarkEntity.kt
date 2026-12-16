package io.github.gamug.evangeliza.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmark")
data class BookmarkEntity(
    @PrimaryKey
    @ColumnInfo(name = "verse_id")
    val verseId: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long
)
