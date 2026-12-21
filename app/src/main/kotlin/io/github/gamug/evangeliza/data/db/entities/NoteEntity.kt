package io.github.gamug.evangeliza.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** A note on one verse or one contiguous range inside a chapter; one note per exact range. */
@Entity(
    tableName = "note",
    indices = [
        Index(value = ["first_verse_id", "last_verse_id"], unique = true),
        Index(value = ["updated_at"])
    ]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long,
    @ColumnInfo(name = "first_verse_id")
    val firstVerseId: String,
    @ColumnInfo(name = "last_verse_id")
    val lastVerseId: String,
    @ColumnInfo(name = "body")
    val body: String,
    @Embedded
    val stamps: StampColumns
)
