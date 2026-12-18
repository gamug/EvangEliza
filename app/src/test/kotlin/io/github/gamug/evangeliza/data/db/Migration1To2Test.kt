package io.github.gamug.evangeliza.data.db

import android.database.sqlite.SQLiteDatabase
import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** Builds a real v1 database from the exported `1.json`, then opens it with the current code. */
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
        }

        openMigrated()

        assertEquals(listOf("2"), row("PRAGMA user_version"))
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
        assertIdentityOfVersion2()
    }

    @Test
    fun migratesEmptyUserTables() {
        createVersion1 {}

        openMigrated()

        assertEquals(listOf("2"), row("PRAGMA user_version"))
        assertEquals(listOf("0"), row("SELECT COUNT(*) FROM note"))
        assertEquals(listOf("0"), row("SELECT COUNT(*) FROM highlight"))
        assertIdentityOfVersion2()
    }

    // The identity Room writes after a migration is the compiled one: it must be the exported one.
    private fun assertIdentityOfVersion2() {
        assertEquals(
            listOf(schema(2).getString("identityHash")),
            row("SELECT identity_hash FROM room_master_table WHERE id = 42")
        )
    }

    private fun createVersion1(insert: (SQLiteDatabase) -> Unit) {
        val file = context.getDatabasePath("evangeliza.db")
        file.parentFile?.mkdirs()
        val schema = schema(1)
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            schema.getJSONArray("entities").objects().forEach { entity ->
                val table = entity.getString("tableName")
                val statements =
                    listOf(entity) + entity.optJSONArray("indices")?.objects().orEmpty()
                statements.forEach {
                    db.execSQL(it.getString("createSql").replace("\${TABLE_NAME}", table))
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            for (index in 0 until setup.length()) {
                db.execSQL(setup.getString(index))
            }
            insert(db)
            db.version = 1
        }
    }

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

    private fun schema(version: Int): JSONObject {
        val path = "schemas/io.github.gamug.evangeliza.data.db.EvangelizaDatabase/$version.json"
        return JSONObject(File(path).readText()).getJSONObject("database")
    }

    private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map(::getJSONObject)
}
