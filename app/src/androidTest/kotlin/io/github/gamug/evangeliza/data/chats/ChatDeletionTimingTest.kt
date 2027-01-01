package io.github.gamug.evangeliza.data.chats

import android.content.Context
import android.util.Log
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.data.db.EvangelizaDatabase
import io.github.gamug.evangeliza.domain.chats.AddResult
import io.github.gamug.evangeliza.domain.chats.ChatMessage
import io.github.gamug.evangeliza.domain.chats.MessageRole
import io.github.gamug.evangeliza.domain.chats.SavedExchange
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.ui.reader.quietLogger
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private const val TAG = "ChatDeletionTiming"
private const val DATABASE_NAME = "chat-deletion-timing.db"
private const val CHATS = 300
private const val EXCHANGES = 10
private const val VERSES = 3
private const val LIMIT_MILLIS = 1_000L
private const val NS_PER_MS = 1_000_000.0
private const val JOHN = 43
private const val MIDDLE = CHATS / 2

/**
 * Deleting one chat and all of them stay under a second with 300 chats of 10 exchanges (WI-032, AC-FR035-01). It
 * runs on its own database file, not the one of the app, with the real Room repository, and deletes the file after.
 */
class ChatDeletionTimingTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var database: EvangelizaDatabase
    private lateinit var repository: RoomChatRepository

    @Before
    fun setUp() {
        context.deleteDatabase(DATABASE_NAME)
        database = Room
            .databaseBuilder(context, EvangelizaDatabase::class.java, DATABASE_NAME)
            .build()
        repository = RoomChatRepository(database, quietLogger())
    }

    @After
    fun tearDown() {
        database.close()
        context.deleteDatabase(DATABASE_NAME)
    }

    private fun exchange(chat: Int, number: Int): SavedExchange {
        val base = number * 2
        return SavedExchange(
            title = "chat $chat",
            mode = EffortMode.BUSCAR_EN_DETALLE,
            messages = listOf(
                ChatMessage(base, MessageRole.USER, "pregunta $number del chat $chat"),
                ChatMessage(
                    position = base + 1,
                    role = MessageRole.ASSISTANT,
                    content = "respuesta $number del chat $chat ".repeat(VERSES),
                    versionCode = "rvg_2004",
                    verses = List(VERSES) { VerseId(JOHN, number + 1, it + 1) }
                )
            )
        )
    }

    // Returns the ids of the chats, in the order that they were created.
    private suspend fun seed(): List<Long> = List(CHATS) { chat ->
        var id: Long? = null
        repeat(EXCHANGES) { number ->
            val added = repository.add(id, exchange(chat, number), at = chat * 1L + number)
            id = (added as AddResult.Added).conversationId
        }
        checkNotNull(id)
    }

    private fun rows(table: String): Int =
        database.openHelper.readableDatabase.query("SELECT COUNT(*) FROM $table").use {
            it.moveToFirst()
            it.getInt(0)
        }

    private suspend fun timed(label: String, call: suspend () -> Unit): Long {
        val start = System.nanoTime()
        call()
        val millis = (System.nanoTime() - start) / NS_PER_MS
        Log.i(TAG, "$label.ms=$millis")
        return millis.toLong()
    }

    @Test
    fun deletingOneChatAndDeletingAllTakeUnderASecond() = runBlocking {
        val ids = seed()
        assertEquals(CHATS, repository.count())
        assertEquals(CHATS * EXCHANGES * 2, rows("message"))
        assertEquals(CHATS * EXCHANGES * VERSES, rows("message_verse"))

        val one = timed("deleteOne") { assertTrue(repository.delete(ids[MIDDLE])) }

        assertEquals(CHATS - 1, repository.count())
        assertEquals((CHATS - 1) * EXCHANGES * 2, rows("message"))
        assertTrue("deleting one chat took $one ms", one < LIMIT_MILLIS)

        val all = timed("deleteAll") { repository.deleteAll() }

        assertEquals(0, repository.count())
        assertEquals(0, rows("message"))
        assertEquals(0, rows("message_verse"))
        assertTrue("deleting all chats took $all ms", all < LIMIT_MILLIS)
    }
}
