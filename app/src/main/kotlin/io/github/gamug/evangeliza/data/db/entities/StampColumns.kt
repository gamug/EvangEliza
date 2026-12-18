package io.github.gamug.evangeliza.data.db.entities

import androidx.room.ColumnInfo

/** When a row was created and last changed, in epoch milliseconds. */
data class StampColumns(
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long
)
