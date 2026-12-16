package io.github.gamug.evangeliza.data.db

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import io.github.gamug.evangeliza.data.db.entities.BookmarkEntity
import io.github.gamug.evangeliza.data.db.entities.ConversationEntity
import io.github.gamug.evangeliza.data.db.entities.HighlightEntity
import io.github.gamug.evangeliza.data.db.entities.MessageEntity
import io.github.gamug.evangeliza.data.db.entities.MessageVerseEntity
import io.github.gamug.evangeliza.data.db.entities.NoteEntity
import io.github.gamug.evangeliza.data.db.entities.ReadingHistoryEntity
import io.github.gamug.evangeliza.data.db.entities.ReadingPositionEntity
import io.github.gamug.evangeliza.data.db.entities.SettingEntity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/**
 * The user tables have no DAO yet. Each test writes one entity into its real table, checks that the
 * table has exactly the entity's columns, and reads the values back.
 */
@RunWith(RobolectricTestRunner::class)
class UserTablesMappingTest {
    private val database = DatabaseFactory.inMemory(RuntimeEnvironment.getApplication())

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun settingMatchesItsTable() {
        val setting = SettingEntity(key = "clave", value = "valor")

        assertRowMatches("setting", "key" to setting.key, "value" to setting.value)
    }

    @Test
    fun readingPositionMatchesItsTable() {
        val position = ReadingPositionEntity(0, "a", "1-1-1", updatedAt = 5L)

        assertRowMatches(
            "reading_position",
            "slot" to position.slot,
            "version_code" to position.versionCode,
            "verse_id" to position.verseId,
            "updated_at" to position.updatedAt
        )
    }

    @Test
    fun readingHistoryMatchesItsTable() {
        val visit = ReadingHistoryEntity(7L, "a", "1-1-1", visitedAt = 5L)

        assertRowMatches(
            "reading_history",
            "id" to visit.id,
            "version_code" to visit.versionCode,
            "verse_id" to visit.verseId,
            "visited_at" to visit.visitedAt
        )
    }

    @Test
    fun bookmarkMatchesItsTable() {
        val bookmark = BookmarkEntity("1-1-1", createdAt = 5L)

        assertRowMatches(
            "bookmark",
            "verse_id" to bookmark.verseId,
            "created_at" to bookmark.createdAt
        )
    }

    @Test
    fun highlightMatchesItsTable() {
        val highlight = HighlightEntity("1-1-1", "yellow", createdAt = 5L, updatedAt = 6L)

        assertRowMatches(
            "highlight",
            "verse_id" to highlight.verseId,
            "color" to highlight.color,
            "created_at" to highlight.createdAt,
            "updated_at" to highlight.updatedAt
        )
    }

    @Test
    fun noteMatchesItsTable() {
        val note = NoteEntity("1-1-1", "nota inventada", createdAt = 5L, updatedAt = 6L)

        assertRowMatches(
            "note",
            "verse_id" to note.verseId,
            "body" to note.body,
            "created_at" to note.createdAt,
            "updated_at" to note.updatedAt
        )
    }

    @Test
    fun conversationAndItsMessagesMatchTheirTables() {
        val conversation = ConversationEntity(1L, "título", createdAt = 5L, updatedAt = 6L)
        val message = MessageEntity(2L, conversation.id, 0, "user", "pregunta", createdAt = 7L)
        val sent = MessageVerseEntity(message.id, "1-1-1", "a")

        assertRowMatches(
            "conversation",
            "id" to conversation.id,
            "title" to conversation.title,
            "created_at" to conversation.createdAt,
            "updated_at" to conversation.updatedAt
        )
        assertRowMatches(
            "message",
            "id" to message.id,
            "conversation_id" to message.conversationId,
            "position" to message.position,
            "role" to message.role,
            "content" to message.content,
            "created_at" to message.createdAt
        )
        assertRowMatches(
            "message_verse",
            "message_id" to sent.messageId,
            "verse_id" to sent.verseId,
            "version_code" to sent.versionCode
        )
    }

    private fun assertRowMatches(table: String, vararg row: Pair<String, Any>) {
        val db = database.openHelper.writableDatabase
        val columns = db.query("PRAGMA table_info(`$table`)").use { cursor ->
            buildSet {
                while (cursor.moveToNext()) {
                    add(cursor.getString(cursor.getColumnIndexOrThrow("name")))
                }
            }
        }
        assertEquals(row.map { it.first }.toSet(), columns)

        val values = ContentValues()
        for ((column, value) in row) {
            values.put(column, value.toString())
        }
        db.insert(table, SQLiteDatabase.CONFLICT_ABORT, values)

        db.query("SELECT * FROM `$table`").use { cursor ->
            cursor.moveToFirst()
            for ((column, value) in row) {
                val stored = cursor.getString(cursor.getColumnIndexOrThrow(column))
                assertEquals(column, value.toString(), stored)
            }
        }
    }
}
