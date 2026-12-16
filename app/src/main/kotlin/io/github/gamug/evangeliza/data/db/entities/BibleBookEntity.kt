package io.github.gamug.evangeliza.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey

@Entity(
    tableName = "bible_book",
    primaryKeys = ["version_code", "book_number"],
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
data class BibleBookEntity(
    @ColumnInfo(name = "version_code")
    val versionCode: String,
    @ColumnInfo(name = "book_number")
    val bookNumber: Int,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "testament")
    val testament: String,
    @ColumnInfo(name = "chapter_count")
    val chapterCount: Int
)
