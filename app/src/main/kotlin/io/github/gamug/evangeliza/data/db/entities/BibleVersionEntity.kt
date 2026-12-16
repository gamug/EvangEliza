package io.github.gamug.evangeliza.data.db.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** A row marks a complete import: it is written last in the import transaction (adr-016). */
@Entity(tableName = "bible_version")
data class BibleVersionEntity(
    @PrimaryKey
    @ColumnInfo(name = "code")
    val code: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "coverage")
    val coverage: String,
    @ColumnInfo(name = "license_note")
    val licenseNote: String,
    @ColumnInfo(name = "normalization_version")
    val normalizationVersion: Int,
    @ColumnInfo(name = "verse_count")
    val verseCount: Int,
    @ColumnInfo(name = "source_sha256")
    val sourceSha256: String,
    @ColumnInfo(name = "imported_at")
    val importedAt: Long
)
