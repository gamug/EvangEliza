package io.github.gamug.evangeliza.data.db

import androidx.room.ColumnInfo

/** One verse found by the exact-text scan. */
data class ExactScanRow(
    @ColumnInfo(name = "book")
    val book: Int,
    @ColumnInfo(name = "chapter")
    val chapter: Int,
    @ColumnInfo(name = "verse")
    val verse: Int,
    @ColumnInfo(name = "text")
    val text: String
)
