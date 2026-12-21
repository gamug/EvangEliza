package io.github.gamug.evangeliza.data.db

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class SchemaTest {
    private val context = RuntimeEnvironment.getApplication()
    private var database = DatabaseFactory.build(context)

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun hasEveryReleaseOneTable() {
        val tables = listOf(
            "bible_book",
            "bible_version",
            "bookmark",
            "conversation",
            "highlight",
            "message",
            "message_verse",
            "note",
            "reading_history",
            "reading_position",
            "setting",
            "verse"
        )
        // Tables that Android and Room add for their own bookkeeping.
        val internal = setOf("android_metadata", "room_master_table", "sqlite_sequence")

        assertEquals(tables, names("table").filterNot { it in internal })
    }

    @Test
    fun hasEveryNamedIndex() {
        val indexes = listOf(
            "index_conversation_updated_at",
            "index_highlight_first_verse_id",
            "index_highlight_note_id",
            "index_message_conversation_id_position",
            "index_note_first_verse_id_last_verse_id",
            "index_note_updated_at",
            "index_reading_history_visited_at",
            "index_verse_version_code_verse_id"
        )

        assertEquals(indexes, names("index").filterNot { it.startsWith("sqlite_autoindex_") })
    }

    @Test
    fun reopenedDatabasePassesRoomSchemaValidation() {
        reopenWithoutRoomIdentity()

        assertEquals(listOf("room_master_table"), names("table").filter { it.startsWith("room_") })
    }

    @Test
    fun roomRejectsATableThatDiffersFromItsEntity() {
        database.openHelper.writableDatabase.execSQL("ALTER TABLE note ADD COLUMN extra TEXT")

        val error =
            assertThrows(IllegalStateException::class.java) { reopenWithoutRoomIdentity() }

        assertTrue(error.message.orEmpty().contains("note"))
    }

    // Room compares only its identity hash on a normal open. Without its identity table it
    // validates every table against the entities, then writes the table again.
    private fun reopenWithoutRoomIdentity() {
        database.openHelper.writableDatabase.execSQL("DROP TABLE room_master_table")
        database.close()
        database = DatabaseFactory.build(context)
        database.openHelper.writableDatabase
    }

    private fun names(type: String): List<String> {
        val query = "SELECT name FROM sqlite_master WHERE type = ? ORDER BY name"
        return database.openHelper.readableDatabase.query(query, arrayOf(type)).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(cursor.getString(0))
                }
            }
        }
    }
}
