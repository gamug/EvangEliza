package io.github.gamug.evangeliza.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "reading_history", indices = [Index(value = ["visited_at"])])
data class ReadingHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long,
    @ColumnInfo(name = "version_code")
    val versionCode: String,
    @ColumnInfo(name = "verse_id")
    val verseId: String,
    @ColumnInfo(name = "visited_at")
    val visitedAt: Long
)
