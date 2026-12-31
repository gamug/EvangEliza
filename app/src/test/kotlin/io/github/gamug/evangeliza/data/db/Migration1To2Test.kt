package io.github.gamug.evangeliza.data.db

import android.database.sqlite.SQLiteDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** Builds a real v1 database from the exported `1.json`, then opens it through the whole chain. */
@RunWith(RobolectricTestRunner::class)
class Migration1To2Test {
    private val context = RuntimeEnvironment.getApplication()
    private var database: EvangelizaDatabase? = null

    @After
    fun closeDatabase() {
        database?.close()
    }

    @Test
    fun keepsEveryRowOfTheUserTables() {
        createVersion1 { db ->
            db.execSQL(
                "INSERT INTO bible_version VALUES('a', 'Versión inventada', 'Licencia', " +
                    "'FULL', 1, 3, 'abc', 10)"
            )
            db.execSQL("INSERT INTO bookmark VALUES('1-1-2', 11)")
            db.execSQL("INSERT INTO note VALUES('1-1-3', 'Nota inventada', 12, 13)")
            db.execSQL("INSERT INTO highlight VALUES('1-1-4', 'green', 14, 15)")
            db.execSQL("INSERT INTO conversation VALUES(1, 'Título inventado', 16, 17)")
            db.execSQL("INSERT INTO message VALUES(1, 1, 0, 'user', 'Pregunta inventada', 18)")
        }

        openMigrated()

        assertEquals(listOf("3"), row("PRAGMA user_version"))
        assertEquals(
            listOf("a", "Versión inventada", "Licencia", "FULL", "1", "3", "abc", "10"),
            row("SELECT * FROM bible_version")
        )
        assertEquals(listOf("1-1-2", "11"), row("SELECT verse_id, created_at FROM bookmark"))
        assertEquals(
            listOf("1-1-3", "1-1-3", "Nota inventada", "12", "13"),
            row("SELECT first_verse_id, last_verse_id, body, created_at, updated_at FROM note")
        )
        assertEquals(
            listOf("", "1-1-4", "0", "1-1-4", "0", null, "green", null, "14", "15"),
            row(
                "SELECT version_code, first_verse_id, start_offset, last_verse_id, end_offset, " +
                    "text_hash, color, note_id, created_at, updated_at FROM highlight"
            )
        )
        assertEquals(
            listOf("Título inventado", "16", "17", "buscar"),
            row("SELECT title, created_at, updated_at, mode FROM conversation")
        )
        assertEquals(
            listOf("Pregunta inventada", null, "0"),
            row("SELECT content, version_code, truncated FROM message")
        )
        assertIdentityOfVersion3()
    }

    @Test
    fun migratesEmptyUserTables() {
        createVersion1 {}

        openMigrated()

        assertEquals(listOf("3"), row("PRAGMA user_version"))
        assertEquals(listOf("0"), row("SELECT COUNT(*) FROM note"))
        assertEquals(listOf("0"), row("SELECT COUNT(*) FROM highlight"))
        assertIdentityOfVersion3()
    }

    // The chain 1 -> 2 -> 3 ends with the identity of the compiled schema: the exported 3.json.
    private fun assertIdentityOfVersion3() {
        assertEquals(
            listOf(exportedSchema(3).getString("identityHash")),
            row("SELECT identity_hash FROM room_master_table WHERE id = 42")
        )
    }

    private fun createVersion1(insert: (SQLiteDatabase) -> Unit) =
        createExportedDatabase(context, 1, insert)

    // Room validates the schema after a migration, so a mismatch fails here.
    private fun openMigrated() {
        database = DatabaseFactory.build(context).also { it.openHelper.writableDatabase }
    }

    private fun row(query: String): List<String?> =
        requireNotNull(database).openHelper.readableDatabase.query(query).use { cursor ->
            cursor.moveToFirst()
            val values = (0 until cursor.columnCount).map { cursor.getString(it) }
            check(!cursor.moveToNext()) { "more than one row: $query" }
            values
        }
}
