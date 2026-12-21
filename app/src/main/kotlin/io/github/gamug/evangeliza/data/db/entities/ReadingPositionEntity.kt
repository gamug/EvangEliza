package io.github.gamug.evangeliza.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** A single row: [slot] is always 0. */
@Entity(tableName = "reading_position")
data class ReadingPositionEntity(
    @PrimaryKey
    @ColumnInfo(name = "slot")
    val slot: Int,
    @ColumnInfo(name = "version_code")
    val versionCode: String,
    @ColumnInfo(name = "verse_id")
    val verseId: String,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)
