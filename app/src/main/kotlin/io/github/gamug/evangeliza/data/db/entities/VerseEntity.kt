package io.github.gamug.evangeliza.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "verse",
    primaryKeys = ["version_code", "book", "chapter", "verse"],
    indices = [Index(value = ["version_code", "verse_id"], unique = true)],
    foreignKeys = [
        ForeignKey(
            entity = BibleVersionEntity::class,
            parentColumns = ["code"],
            childColumns = ["version_code"],
            onDelete = ForeignKey.CASCADE,
            deferred = true
        )
    ]
)
data class VerseEntity(
    @ColumnInfo(name = "version_code")
    val versionCode: String,
    @ColumnInfo(name = "book")
    val book: Int,
    @ColumnInfo(name = "chapter")
    val chapter: Int,
    @ColumnInfo(name = "verse")
    val verse: Int,
    @ColumnInfo(name = "verse_id")
    val verseId: String,
    @ColumnInfo(name = "text")
    val text: String,
    @ColumnInfo(name = "normalized_text")
    val normalizedText: String
)
