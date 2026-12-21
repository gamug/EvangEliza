package io.github.gamug.evangeliza.data.db

import androidx.room.ColumnInfo

/** A note without its body. */
data class NoteHeaderRow(
    @ColumnInfo(name = "id")
    val id: Long,
    @ColumnInfo(name = "first_verse_id")
    val firstVerseId: String,
    @ColumnInfo(name = "last_verse_id")
    val lastVerseId: String,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)
