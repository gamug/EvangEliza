package io.github.gamug.evangeliza.data.db

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import io.github.gamug.evangeliza.data.db.entities.BookmarkEntity
import io.github.gamug.evangeliza.data.db.entities.ConversationEntity
import io.github.gamug.evangeliza.data.db.entities.HighlightEntity
import io.github.gamug.evangeliza.data.db.entities.HighlightLinkColumns
import io.github.gamug.evangeliza.data.db.entities.HighlightPlaceColumns
import io.github.gamug.evangeliza.data.db.entities.MessageEntity
import io.github.gamug.evangeliza.data.db.entities.MessageVerseEntity
import io.github.gamug.evangeliza.data.db.entities.NoteEntity
import io.github.gamug.evangeliza.data.db.entities.ReadingHistoryEntity
import io.github.gamug.evangeliza.data.db.entities.ReadingPositionEntity
import io.github.gamug.evangeliza.data.db.entities.SettingEntity
import io.github.gamug.evangeliza.data.db.entities.StampColumns
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/**
 * Each test writes one user entity into its real table, checks that the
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
        // The highlight points to a note, which must exist first.
        val note = note()
        assertNoteRowMatches(note)
        val highlight = HighlightEntity(
            id = 3L,
            place = HighlightPlaceColumns("a", "1-1-1", 2, "1-1-2", 4),
            textHash = "huella",
            color = "yellow",
            link = HighlightLinkColumns(note.id, createdAt = 5L, updatedAt = 6L)
        )

        assertRowMatches(
            "highlight",
            "id" to highlight.id,
            "version_code" to highlight.place.versionCode,
            "first_verse_id" to highlight.place.firstVerseId,
            "start_offset" to highlight.place.startOffset,
            "last_verse_id" to highlight.place.lastVerseId,
            "end_offset" to highlight.place.endOffset,
            "text_hash" to requireNotNull(highlight.textHash),
            "color" to highlight.color,
            "note_id" to requireNotNull(highlight.link.noteId),
            "created_at" to highlight.link.createdAt,
            "updated_at" to highlight.link.updatedAt
        )
    }

    @Test
    fun noteMatchesItsTable() {
        assertNoteRowMatches(note())
    }

    private fun note() = NoteEntity(
        4L,
        "1-1-1",
        "1-1-2",
        "nota inventada",
        StampColumns(createdAt = 5L, updatedAt = 6L)
    )

    private fun assertNoteRowMatches(note: NoteEntity) {
        assertRowMatches(
            "note",
            "id" to note.id,
            "first_verse_id" to note.firstVerseId,
            "last_verse_id" to note.lastVerseId,
            "body" to note.body,
            "created_at" to note.stamps.createdAt,
            "updated_at" to note.stamps.updatedAt
        )
    }

    @Test
    fun conversationAndItsMessagesMatchTheirTables() {
        val conversation =
            ConversationEntity(1L, "título", createdAt = 5L, updatedAt = 6L, mode = "buscar")
        val message = MessageEntity(
            2L,
            conversation.id,
            0,
            "assistant",
            "respuesta",
            createdAt = 7L,
            versionCode = "a",
            truncated = true
        )
        val sent = MessageVerseEntity(message.id, "1-1-1", "a")

        assertRowMatches(
            "conversation",
            "id" to conversation.id,
            "title" to conversation.title,
            "created_at" to conversation.createdAt,
            "updated_at" to conversation.updatedAt,
            "mode" to conversation.mode
        )
        assertRowMatches(
            "message",
            "id" to message.id,
            "conversation_id" to message.conversationId,
            "position" to message.position,
            "role" to message.role,
            "content" to message.content,
            "created_at" to message.createdAt,
            "version_code" to requireNotNull(message.versionCode),
            "truncated" to if (message.truncated) 1 else 0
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
