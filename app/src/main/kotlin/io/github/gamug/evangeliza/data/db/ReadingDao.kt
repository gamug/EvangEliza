package io.github.gamug.evangeliza.data.db

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Query

/** One completely imported version. */
data class VersionRow(
    @ColumnInfo(name = "code")
    val code: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "coverage")
    val coverage: String
)

/** One completely imported version with the license note of its CSV. */
data class VersionNoteRow(
    @ColumnInfo(name = "code")
    val code: String,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "coverage")
    val coverage: String,
    @ColumnInfo(name = "license_note")
    val licenseNote: String
)

/** What the import record of a version says about it. */
data class ImportRecordRow(
    @ColumnInfo(name = "coverage")
    val coverage: String,
    @ColumnInfo(name = "verse_count")
    val verseCount: Int
)

/** The text of one verse, by its id. */
data class VerseTextRow(
    @ColumnInfo(name = "verse_id")
    val verseId: String,
    @ColumnInfo(name = "text")
    val text: String
)

/** Read-only queries of the reading screens that [BibleDao] does not already have. */
@Dao
interface ReadingDao {
    @Query("SELECT code, name, coverage FROM bible_version")
    suspend fun versions(): List<VersionRow>

    @Query("SELECT code, name, coverage, license_note FROM bible_version")
    suspend fun versionNotes(): List<VersionNoteRow>

    @Query("SELECT coverage, verse_count FROM bible_version WHERE code = :code")
    suspend fun importRecord(code: String): ImportRecordRow?

    @Query("SELECT book_number FROM bible_book WHERE version_code = :code ORDER BY book_number")
    suspend fun bookNumbers(code: String): List<Int>

    @Query(
        "SELECT COUNT(*) FROM verse WHERE version_code = :code AND book = :book " +
            "AND chapter = :chapter"
    )
    suspend fun countChapterVerses(code: String, book: Int, chapter: Int): Int

    /** [ids] are verse ids such as "1-1-1"; at most 200 at a time. */
    @Query("SELECT verse_id, text FROM verse WHERE version_code = :code AND verse_id IN (:ids)")
    suspend fun verseTexts(code: String, ids: List<String>): List<VerseTextRow>
}
