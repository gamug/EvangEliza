package io.github.gamug.evangeliza.data.db.entities

import androidx.room.ColumnInfo

/** The note that created a highlight, if any, and the row times. */
data class HighlightLinkColumns(
    @ColumnInfo(name = "note_id")
    val noteId: Long?,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)
