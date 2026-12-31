package io.github.gamug.evangeliza.domain.chats

import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.testing.FakeChatRepository
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.RecordingLogSink
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenChatSessionTest {
    private val repository = FakeChatRepository()
    private val logger = RedactingLogger(RecordingLogSink())
    private val history = HistorySetting(FakeSettingsRepository(), logger)
    private val saved = SavedChats(repository, history, logger) { 77L }
    private val session = OpenChatSession(saved, conversationId = null)

    private fun exchange(title: String, position: Int = 0) = SavedExchange(
        title,
        EffortMode.BUSCAR,
        listOf(
            ChatMessage(position, MessageRole.USER, title),
            ChatMessage(position + 1, MessageRole.EMPTY, ChatContent.NO_RESULTS, "rvg_2004")
        )
    )

    @Test
    fun twoSavesShareOneChatAndTheFirstCreatesIt() = runTest {
        assertEquals(SessionSave.DONE, session.save(exchange("uno", 0)))
        assertEquals(1L, session.conversationId)
        assertEquals(SessionSave.DONE, session.save(exchange("dos", 2)))

        assertEquals(setOf(1L), repository.chats)
        assertEquals(listOf(0, 1, 2, 3), repository.messages.getValue(1L).map { it.position })
        assertEquals("uno", repository.titles[1L])
    }

    @Test
    fun aFailedExchangeIsTriedAgainWithTheNextOneAndInOrder() = runTest {
        repository.failingTitles += "uno"
        assertEquals(SessionSave.FAILED, session.save(exchange("uno", 0)))
        assertEquals(1, session.missing)
        assertNull(session.conversationId)

        repository.failingTitles.clear()
        assertEquals(SessionSave.DONE, session.save(exchange("dos", 2)))

        assertEquals(listOf("uno", "dos"), repository.finished)
        assertEquals(0, session.missing)
        assertEquals(listOf(0, 1, 2, 3), repository.messages.getValue(1L).map { it.position })
    }

    @Test
    fun anExchangeThatKeepsFailingDoesNotBlockTheOthers() = runTest {
        repository.failingTitles += "uno"
        session.save(exchange("uno", 0))

        assertEquals(SessionSave.FAILED, session.save(exchange("dos", 2)))
        assertEquals(SessionSave.FAILED, session.save(exchange("tres", 4)))

        assertEquals(listOf("dos", "tres"), repository.finished)
        assertEquals(1, session.missing)
        assertEquals(setOf(1L), repository.chats)
    }

    @Test
    fun heldExchangesAreTriedOldestFirstAndNeedNoNewOne() = runTest {
        repository.failingTitles += setOf("a", "b", "c")
        session.save(exchange("a", 0))
        session.save(exchange("b", 2))
        session.save(exchange("c", 4))
        assertEquals(3, session.missing)

        repository.failingTitles.clear()
        assertEquals(SessionSave.DONE, session.save(null))

        assertEquals(listOf("a", "b", "c"), repository.finished)
        assertEquals(0, session.missing)
    }

    @Test
    fun aRetryWithNothingHeldWritesNothing() = runTest {
        assertEquals(SessionSave.DONE, session.save(null))

        assertTrue(repository.started.isEmpty())
    }

    @Test
    fun theSwitchTurnedOffDropsTheHeldExchangesForGood() = runTest {
        repository.failingTitles += "uno"
        session.save(exchange("uno", 0))

        history.change(on = false)
        assertEquals(SessionSave.DONE, session.save(exchange("dos", 2)))
        history.change(on = true)
        repository.failingTitles.clear()
        assertEquals(SessionSave.DONE, session.save(exchange("tres", 4)))

        assertEquals(0, session.missing)
        assertEquals(listOf("tres"), repository.finished)
    }

    @Test
    fun aDeletedChatIsGoneAndIsNeverCreatedAgain() = runTest {
        session.save(exchange("uno", 0))
        repository.chats.clear()

        assertEquals(SessionSave.GONE, session.save(exchange("dos", 2)))
        assertEquals(SessionSave.GONE, session.save(exchange("tres", 4)))

        assertTrue(repository.chats.isEmpty())
        assertEquals(0, session.missing)
        assertEquals(1L, session.conversationId)
    }

    @Test
    fun aGoneChatDropsAnExchangeThatFailedInTheSameSave() = runTest {
        session.save(exchange("uno", 0))
        repository.failingTitles += "dos"
        session.save(exchange("dos", 2))
        assertEquals(1, session.missing)
        repository.chats.clear()

        assertEquals(SessionSave.GONE, session.save(exchange("tres", 4)))

        assertEquals(0, session.missing)
    }

    @Test
    fun aDeletedChatClearsWhatWasHeld() = runTest {
        session.save(exchange("uno", 0))
        repository.failingTitles += "dos"
        session.save(exchange("dos", 2))
        assertEquals(1, session.missing)

        repository.failingTitles.clear()
        repository.chats.clear()

        assertEquals(SessionSave.GONE, session.save(null))
        assertEquals(0, session.missing)
    }
}
