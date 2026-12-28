package io.github.gamug.evangeliza.data.db

import androidx.room.Dao
import androidx.room.Query

/** Reads and writes the key-value rows of the `setting` table. */
@Dao
interface SettingDao {
    @Query("SELECT value FROM setting WHERE key = :key")
    suspend fun value(key: String): String?

    @Query("INSERT OR REPLACE INTO setting(key, value) VALUES(:key, :value)")
    suspend fun put(key: String, value: String)

    @Query("DELETE FROM setting WHERE key = :key")
    suspend fun delete(key: String)
}
