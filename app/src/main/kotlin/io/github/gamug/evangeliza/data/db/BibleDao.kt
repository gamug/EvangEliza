package io.github.gamug.evangeliza.data.db

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.RoomRawQuery
import io.github.gamug.evangeliza.data.db.entities.BibleBookEntity
import io.github.gamug.evangeliza.data.db.entities.BibleVersionEntity
import io.github.gamug.evangeliza.data.db.entities.VerseEntity

/** The import state of one stored version. */
data class VersionStateRow(
    @ColumnInfo(name = "code")
    val code: String,
    @ColumnInfo(name = "normalization_version")
    val normalizationVersion: Int
)

@Dao
interface BibleDao {
    @Insert
    suspend fun insertVersion(version: BibleVersionEntity)

    @Insert
    suspend fun insertBooks(books: List<BibleBookEntity>)

    @Insert
    suspend fun insertVerses(verses: List<VerseEntity>)

    /** Deletes the version row; its books and verses go with it through the cascade. */
    @Query("DELETE FROM bible_version WHERE code = :code")
    suspend fun deleteVersion(code: String)

    @Query("SELECT code, normalization_version FROM bible_version")
    suspend fun versionStates(): List<VersionStateRow>

    @Query("SELECT COUNT(*) FROM verse WHERE version_code = :code")
    suspend fun countVerses(code: String): Int

    @Query(
        "SELECT * FROM verse WHERE version_code = :code AND book = :book " +
            "AND chapter = :chapter ORDER BY verse"
    )
    suspend fun chapter(code: String, book: Int, chapter: Int): List<VerseEntity>

    @Query("SELECT * FROM bible_book WHERE version_code = :code ORDER BY book_number")
    suspend fun books(code: String): List<BibleBookEntity>

    @Query("SELECT * FROM verse WHERE version_code = :code AND verse_id = :verseId")
    suspend fun verseById(code: String, verseId: String): VerseEntity?

    /** Runs the scan built by `exactScanQuery`; the rows come back in Bible order. */
    @RawQuery
    suspend fun exactScan(query: RoomRawQuery): List<ExactScanRow>
}
