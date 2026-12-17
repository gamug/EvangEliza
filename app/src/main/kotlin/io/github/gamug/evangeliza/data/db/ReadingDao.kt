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

/** Read-only queries of the reading screens that [BibleDao] does not already have. */
@Dao
interface ReadingDao {
    @Query("SELECT code, name, coverage FROM bible_version")
    suspend fun versions(): List<VersionRow>

    @Query(
        "SELECT COUNT(*) FROM verse WHERE version_code = :code AND book = :book " +
            "AND chapter = :chapter"
    )
    suspend fun countChapterVerses(code: String, book: Int, chapter: Int): Int
}
