package io.github.gamug.evangeliza.data.db

import android.database.sqlite.SQLiteDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** Builds a real v2 database from the exported `2.json`, then opens it with the current code. */
@RunWith(RobolectricTestRunner::class)
class Migration2To3Test {
    private val context = RuntimeEnvironment.getApplication()
    private var database: EvangelizaDatabase? = null

    @After
    fun closeDatabase() {
        database?.close()
    }

    @Test
    fun keepsEveryRowOfTheChatTablesAndAppliesTheDefaults() {
        createExportedDatabase(context, 2, ::insertChat)

        open()

        assertEquals(listOf("3"), row("PRAGMA user_version"))
        assertEquals(
            listOf("1", "Título inventado", "5", "6", "buscar"),
            row("SELECT id, title, created_at, updated_at, mode FROM conversation")
        )
        assertEquals(
            listOf("1", "1", "0", "user", "Pregunta inventada", "7", null, "0"),
            row(
                "SELECT id, conversation_id, position, role, content, created_at, " +
                    "version_code, truncated FROM message WHERE id = 1"
            )
        )
        assertEquals(
            listOf("2", "assistant", "Respuesta inventada", "8", null, "0"),
            row(
                "SELECT id, role, content, created_at, version_code, truncated " +
                    "FROM message WHERE id = 2"
            )
        )
        assertEquals(
            listOf("2", "43-3-16", "a"),
            row("SELECT message_id, verse_id, version_code FROM message_verse")
        )
        assertEquals(listOf("2"), row("SELECT COUNT(*) FROM message"))
        assertEquals(listOf("1-1-2", "11"), row("SELECT verse_id, created_at FROM bookmark"))
    }

    @Test
    fun migratesEmptyChatTables() {
        createExportedDatabase(context, 2) {}

        open()

        assertEquals(listOf("3"), row("PRAGMA user_version"))
        assertEquals(listOf("0"), row("SELECT COUNT(*) FROM conversation"))
        assertEquals(listOf("0"), row("SELECT COUNT(*) FROM message"))
    }

    @Test
    fun theIdentityRoomWritesIsTheOneOfTheExportedVersion3() {
        createExportedDatabase(context, 2) {}

        open()

        assertEquals(
            listOf(exportedSchema(3).getString("identityHash")),
            row("SELECT identity_hash FROM room_master_table WHERE id = 42")
        )
    }

    @Test
    fun theExportedVersion3DeclaresTheAddedColumnsWithTheirDefaults() {
        val schema = exportedSchema(3)
        val entities = schema.getJSONArray("entities").objects().associateBy {
            it.getString("tableName")
        }
        val conversation = requireNotNull(entities["conversation"]).getString("createSql")
        val message = requireNotNull(entities["message"]).getString("createSql")

        assertEquals(3, schema.getInt("version"))
        assertTrue(conversation, conversation.contains("`mode` TEXT NOT NULL DEFAULT 'buscar'"))
        assertTrue(message, message.contains("`version_code` TEXT,"))
        assertTrue(message, message.contains("`truncated` INTEGER NOT NULL DEFAULT 0"))
    }

    @Test
    fun theExportedVersion2StaysAsItWas() {
        val conversation = exportedSchema(2).getJSONArray("entities").objects().first {
            it.getString("tableName") == "conversation"
        }

        assertTrue(!conversation.getString("createSql").contains("`mode`"))
    }

    private fun insertChat(db: SQLiteDatabase) {
        db.execSQL("INSERT INTO bookmark VALUES('1-1-2', 11)")
        db.execSQL("INSERT INTO conversation VALUES(1, 'Título inventado', 5, 6)")
        db.execSQL("INSERT INTO message VALUES(1, 1, 0, 'user', 'Pregunta inventada', 7)")
        db.execSQL("INSERT INTO message VALUES(2, 1, 1, 'assistant', 'Respuesta inventada', 8)")
        db.execSQL("INSERT INTO message_verse VALUES(2, '43-3-16', 'a')")
    }

    // Room validates the schema after a migration, so a mismatch fails here.
    private fun open() {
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
