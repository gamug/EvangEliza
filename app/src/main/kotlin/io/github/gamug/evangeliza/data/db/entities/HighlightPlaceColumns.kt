package io.github.gamug.evangeliza.data.db.entities

import androidx.room.ColumnInfo

/**
 * Where a highlight is: the version it was made in, and UTF-16 offsets into the verse text of that
 * version. [startOffset] is inclusive in the first verse, [endOffset] exclusive in the last one.
 */
data class HighlightPlaceColumns(
    @ColumnInfo(name = "version_code")
    val versionCode: String,
    @ColumnInfo(name = "first_verse_id")
    val firstVerseId: String,
    @ColumnInfo(name = "start_offset")
    val startOffset: Int,
    @ColumnInfo(name = "last_verse_id")
    val lastVerseId: String,
    @ColumnInfo(name = "end_offset")
    val endOffset: Int
)
