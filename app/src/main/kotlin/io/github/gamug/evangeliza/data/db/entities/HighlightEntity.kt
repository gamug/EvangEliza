package io.github.gamug.evangeliza.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** A run of exact words. A null [textHash] means whole verses in every version. */
@Entity(
    tableName = "highlight",
    indices = [
        Index(value = ["first_verse_id"]),
        Index(value = ["note_id"], unique = true)
    ],
    foreignKeys = [
        ForeignKey(
            entity = NoteEntity::class,
            parentColumns = ["id"],
            childColumns = ["note_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class HighlightEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long,
    @Embedded
    val place: HighlightPlaceColumns,
    @ColumnInfo(name = "text_hash")
    val textHash: String?,
    @ColumnInfo(name = "color")
    val color: String,
    @Embedded
    val link: HighlightLinkColumns
)
