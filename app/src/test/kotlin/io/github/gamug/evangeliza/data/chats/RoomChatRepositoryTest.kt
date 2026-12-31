package io.github.gamug.evangeliza.data.chats

import androidx.room.useWriterConnection
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.data.db.DatabaseFactory
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.chats.AddResult
import io.github.gamug.evangeliza.domain.chats.ChatMessage
import io.github.gamug.evangeliza.domain.chats.MessageRole
import io.github.gamug.evangeliza.domain.chats.SavedExchange
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.testing.RecordingLogSink
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class RoomChatRepositoryTest {
    private val database = DatabaseFactory.inMemory(RuntimeEnvironment.getApplication())
    private val sink = RecordingLogSink()
    private val repository = RoomChatRepository(database, RedactingLogger(sink))
    private val john316 = VerseId(43, 3, 16)
    private val john317 = VerseId(43, 3, 17)

    @After
    fun closeDatabase() {
        database.close()
    }

    private fun question(position: Int, text: String = "Pregunta inventada") =
        ChatMessage(position, MessageRole.USER, text)

    private fun answer(position: Int, vararg verses: VerseId) = ChatMessage(
        position,
        MessageRole.ASSISTANT,
        "Respuesta inventada",
        versionCode = "rvg_2004",
        truncated = true,
        verses = verses.toList()
    )

    private fun exchange(
        title: String = "Título inventado",
        mode: EffortMode = EffortMode.BUSCAR_EN_DETALLE,
        messages: List<ChatMessage> = listOf(question(0), answer(1, john316))
    ) = SavedExchange(title, mode, messages)

    private suspend fun create(at: Long = 10, exchange: SavedExchange = exchange()): Long =
        (repository.add(null, exchange, at) as AddResult.Added).conversationId

    private suspend fun execute(sql: String) {
        database.useWriterConnection { connection -> connection.usePrepared(sql) { it.step() } }
    }

    private suspend fun count(table: String): Long = database.useWriterConnection { connection ->
        connection.usePrepared("SELECT COUNT(*) FROM $table") {
            it.step()
            it.getLong(0)
        }
    }

    private suspend fun failInsertsInto(table: String, condition: String = "") = execute(
        "CREATE TRIGGER injected BEFORE INSERT ON $table $condition " +
            "BEGIN SELECT RAISE(ABORT, 'injected'); END"
    )

    @Test
    fun creatingAChatStoresItsTitleModeAndTimes() = runBlocking {
        val id = create(at = 10)

        val chat = requireNotNull(repository.open(id))
        assertEquals("Título inventado", chat.conversation.title)
        assertEquals(EffortMode.BUSCAR_EN_DETALLE, chat.conversation.mode)
        assertTrue(chat.conversation.modeKnown)
        assertEquals(10L, chat.conversation.createdAt)
        assertEquals(10L, chat.conversation.updatedAt)
        assertEquals(listOf(question(0), answer(1, john316)), chat.messages)
    }

    @Test
    fun addingToAChatMovesModeAndUpdatedAtButNotTitleOrCreation() = runBlocking {
        val id = create(at = 10)

        val result = repository.add(
            id,
            exchange(
                title = "Otro título",
                mode = EffortMode.BUSCAR,
                messages = listOf(question(2), answer(3))
            ),
            at = 20
        )

        assertEquals(AddResult.Added(id), result)
        val chat = requireNotNull(repository.open(id))
        assertEquals("Título inventado", chat.conversation.title)
        assertEquals(EffortMode.BUSCAR, chat.conversation.mode)
        assertEquals(10L, chat.conversation.createdAt)
        assertEquals(20L, chat.conversation.updatedAt)
        assertEquals(listOf(0, 1, 2, 3), chat.messages.map { it.position })
        assertEquals(1L, count("conversation"))
    }

    @Test
    fun addingToADeletedChatIsGoneAndNeverCreatesItAgain() = runBlocking {
        val id = create()
        repository.delete(id)

        val result = repository.add(id, exchange(), at = 30)

        assertEquals(AddResult.Gone, result)
        assertEquals(0L, count("conversation"))
        assertEquals(0L, count("message"))
        assertEquals(0L, count("message_verse"))
    }

    @Test
    fun listsTheNewestChatFirst() = runBlocking {
        val old = create(at = 10)
        val recent = create(at = 30)
        val middle = create(at = 20)

        assertEquals(listOf(recent, middle, old), repository.list().map { it.id })
    }

    @Test
    fun opensMessagesInOrderOfPositionWithTheirVersesInVerseOrder() = runBlocking {
        val id = create(
            exchange = exchange(
                messages = listOf(
                    answer(7, john317, john316, VerseId(43, 3, 2)),
                    question(2),
                    ChatMessage(4, MessageRole.EMPTY, "no_results")
                )
            )
        )

        val messages = requireNotNull(repository.open(id)).messages

        assertEquals(listOf(2, 4, 7), messages.map { it.position })
        assertEquals(
            listOf(VerseId(43, 3, 2), john316, john317),
            messages.last().verses
        )
        assertEquals(
            listOf(MessageRole.USER, MessageRole.EMPTY, MessageRole.ASSISTANT),
            messages.map { it.role }
        )
        assertEquals("rvg_2004", messages.last().versionCode)
        assertTrue(messages.last().truncated)
        assertNull(messages.first().versionCode)
        assertFalse(messages.first().truncated)
    }

    @Test
    fun theVerseRowsKeepTheVersionOfTheirMessage() = runBlocking {
        create()

        val versions = database.useWriterConnection { connection ->
            connection.usePrepared("SELECT DISTINCT version_code FROM message_verse") {
                buildList {
                    while (it.step()) add(it.getText(0))
                }
            }
        }

        assertEquals(listOf("rvg_2004"), versions)
    }

    @Test
    fun aStoredVerseIdThatCannotBeReadIsLeftOutAndTheChatStillOpens() = runBlocking {
        val id = create()
        execute(
            "INSERT INTO message_verse (message_id, verse_id, version_code) " +
                "SELECT id, 'not-a-verse', 'rvg_2004' FROM message WHERE role = 'assistant'"
        )

        assertEquals(listOf(john316), requireNotNull(repository.open(id)).messages[1].verses)
    }

    @Test
    fun anAnswerCitingTheSameVerseTwiceSavesWithoutAKeyError() = runBlocking {
        val id = create(
            exchange = exchange(messages = listOf(question(0), answer(1, john316, john316)))
        )

        assertEquals(listOf(john316), requireNotNull(repository.open(id)).messages[1].verses)
        assertEquals(1L, count("message_verse"))
    }

    @Test
    fun openingAChatThatDoesNotExistIsNull() = runBlocking {
        assertNull(repository.open(99))
    }

    @Test
    fun renamingChangesOnlyTheTitle() = runBlocking {
        val id = create(at = 10)

        assertTrue(repository.rename(id, "Nombre nuevo"))

        val chat = requireNotNull(repository.open(id)).conversation
        assertEquals("Nombre nuevo", chat.title)
        assertEquals(10L, chat.updatedAt)
        assertFalse(repository.rename(99, "Nada"))
    }

    @Test
    fun deletingOneChatRemovesItsMessagesAndVersesThroughTheForeignKeys() = runBlocking {
        val kept = create()
        val deleted = create()
        val foreignKeys = database.useWriterConnection { connection ->
            connection.usePrepared("PRAGMA foreign_keys") {
                it.step()
                it.getLong(0)
            }
        }
        assertEquals(1L, foreignKeys)

        assertTrue(repository.delete(deleted))

        assertFalse(repository.exists(deleted))
        assertTrue(repository.exists(kept))
        assertEquals(1L, count("conversation"))
        assertEquals(2L, count("message"))
        assertEquals(1L, count("message_verse"))
        assertFalse(repository.delete(deleted))
    }

    @Test
    fun deletingAllRemovesEveryChatAndItsRows() = runBlocking {
        create()
        create()

        repository.deleteAll()

        assertEquals(0, repository.count())
        assertEquals(0L, count("message"))
        assertEquals(0L, count("message_verse"))
    }

    @Test
    fun countsAndFindsChats() = runBlocking {
        assertEquals(0, repository.count())
        val id = create()
        create()

        assertEquals(2, repository.count())
        assertTrue(repository.exists(id))
        assertFalse(repository.exists(id + 100))
    }

    @Test
    fun aFailedWriteLeavesNoPartialData() = runBlocking {
        failInsertsInto("message_verse")

        val error = assertThrows(DomainException::class.java) { runBlocking { create() } }

        assertEquals(ErrorCode.DATA_DAMAGED, error.code)
        assertEquals(0L, count("conversation"))
        assertEquals(0L, count("message"))
        assertEquals(0L, count("message_verse"))
    }

    @Test
    fun aSaveIsOneTransactionSoALateFailureKeepsTheEarlierMessageOut() = runBlocking {
        val id = create(at = 10)
        failInsertsInto("message", "WHEN NEW.position = 3")

        val error = assertThrows(DomainException::class.java) {
            runBlocking {
                repository.add(
                    id,
                    exchange(
                        mode = EffortMode.BUSCAR,
                        messages = listOf(question(2), answer(3, john317))
                    ),
                    at = 20
                )
            }
        }

        assertEquals(ErrorCode.DATA_DAMAGED, error.code)
        val chat = requireNotNull(repository.open(id))
        assertEquals(listOf(0, 1), chat.messages.map { it.position })
        assertEquals(10L, chat.conversation.updatedAt)
        assertEquals(EffortMode.BUSCAR_EN_DETALLE, chat.conversation.mode)
        assertEquals(1L, count("message_verse"))
    }

    @Test
    fun anUnknownRoleIsSkippedWithAWarningThatHoldsOnlyACount() = runBlocking {
        val id = create()
        execute(
            "INSERT INTO message(conversation_id, position, role, content, created_at) " +
                "VALUES($id, 5, 'sistema', 'Texto secreto', 1)"
        )

        val messages = requireNotNull(repository.open(id)).messages

        assertEquals(listOf(0, 1), messages.map { it.position })
        val entry = sink.entries.single()
        assertEquals(LogLevel.WARN, entry.level)
        assertTrue(entry.text, entry.text.contains("skipped=1"))
        assertFalse(entry.text.contains("sistema"))
        assertFalse(entry.text.contains("Texto secreto"))
    }

    @Test
    fun theLastPositionCountsAnUnknownRoleAndTheNextAddAfterItSucceeds() = runBlocking {
        val id = create()
        execute(
            "INSERT INTO message(conversation_id, position, role, content, created_at) " +
                "VALUES($id, 5, 'sistema', 'Texto secreto', 1)"
        )

        val opened = requireNotNull(repository.open(id))

        assertEquals(listOf(0, 1), opened.messages.map { it.position })
        assertEquals(5, opened.lastPosition)
        val next = opened.lastPosition + 1
        val added = repository.add(
            id,
            exchange(messages = listOf(question(next), answer(next + 1))),
            11
        )
        assertEquals(AddResult.Added(id), added)
        assertEquals(
            listOf(0, 1, 6, 7),
            requireNotNull(repository.open(id)).messages.map {
                it.position
            }
        )
    }

    @Test
    fun theLastPositionIsTheHighestOfAChatWithKnownRoles() = runBlocking {
        val id = create()

        assertEquals(1, requireNotNull(repository.open(id)).lastPosition)
    }

    @Test
    fun anUnknownModeReadsAsBuscarAndIsNotKnown() = runBlocking {
        val id = create()
        execute("UPDATE conversation SET mode = 'modo_del_futuro' WHERE id = $id")

        val listed = repository.list().single()
        val opened = requireNotNull(repository.open(id)).conversation

        assertEquals(EffortMode.BUSCAR, listed.mode)
        assertFalse(listed.modeKnown)
        assertEquals(listed, opened)
    }

    @Test
    fun everyModeRoundTrips() = runBlocking {
        EffortMode.entries.forEach { mode ->
            val id = create(exchange = exchange(mode = mode))

            val saved = requireNotNull(repository.open(id)).conversation
            assertEquals(mode, saved.mode)
            assertTrue(saved.modeKnown)
        }
    }

    @Test
    fun noLogLineHoldsAQuestionAnAnswerOrAVerse() = runBlocking {
        val id = create()
        repository.open(id)
        repository.list()

        assertTrue(sink.entries.isEmpty())
    }
}
