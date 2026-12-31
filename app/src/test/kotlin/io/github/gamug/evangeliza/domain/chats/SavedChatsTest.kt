package io.github.gamug.evangeliza.domain.chats

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.RecordingLogSink
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Test helper: an in-memory store whose adds can wait on a gate or fail. */
private class FakeChats : ChatRepository {
    val started = mutableListOf<String>()
    val finished = mutableListOf<String>()
    val chats = mutableSetOf<Long>()
    var gate: CompletableDeferred<Unit>? = null
    var failure: ErrorCode? = null
    private var nextId = 1L

    override suspend fun add(conversationId: Long?, exchange: SavedExchange, at: Long): AddResult {
        started.add(exchange.title)
        gate?.await()
        failure?.let { throw DomainException(it, "write failed") }
        val id = conversationId ?: nextId++.also { chats.add(it) }
        if (id !in chats) return AddResult.Gone
        finished.add(exchange.title)
        return AddResult.Added(id)
    }

    override suspend fun list(): List<SavedConversation> = emptyList()

    override suspend fun open(id: Long): OpenedChat? = null

    override suspend fun rename(id: Long, title: String): Boolean {
        failure?.let { throw DomainException(it, "write failed") }
        return id in chats
    }

    override suspend fun delete(id: Long): Boolean {
        failure?.let { throw DomainException(it, "write failed") }
        return chats.remove(id)
    }

    override suspend fun deleteAll() {
        failure?.let { throw DomainException(it, "write failed") }
        chats.clear()
    }

    override suspend fun count(): Int = chats.size

    override suspend fun exists(id: Long): Boolean = id in chats
}

@OptIn(ExperimentalCoroutinesApi::class)
class SavedChatsTest {
    private val repository = FakeChats()
    private val settings = FakeSettingsRepository()
    private val sink = RecordingLogSink()
    private val logger = RedactingLogger(sink)
    private val history = HistorySetting(settings, logger)
    private val savedChats = SavedChats(repository, history, logger) { 77L }

    private fun exchange(title: String = "Pregunta inventada") = SavedExchange(
        title,
        EffortMode.BUSCAR,
        listOf(ChatMessage(0, MessageRole.USER, "Texto secreto de la pregunta"))
    )

    @Test
    fun savesAnExchangeWhileTheSwitchIsOn() = runTest {
        val outcome = savedChats.add(null, exchange())

        assertEquals(SaveOutcome.Saved(1), outcome)
        assertEquals(listOf("Pregunta inventada"), repository.finished)
    }

    @Test
    fun savesNothingWhileTheSwitchIsOff() = runTest {
        history.change(on = false)

        assertEquals(SaveOutcome.NotSaved, savedChats.add(null, exchange()))

        assertTrue(repository.started.isEmpty())
    }

    @Test
    fun savesNothingWhileTheSwitchCannotBeRead() = runTest {
        settings.failReads = true

        assertEquals(SaveOutcome.NotSaved, savedChats.add(null, exchange()))
        assertTrue(repository.started.isEmpty())

        settings.failReads = false
        assertEquals(SaveOutcome.Saved(1), savedChats.add(null, exchange()))
    }

    @Test
    fun addingToAChatThatWasDeletedIsGoneAndNeverCreatesItAgain() = runTest {
        val id = (savedChats.add(null, exchange()) as SaveOutcome.Saved).conversationId
        savedChats.delete(id)

        assertEquals(SaveOutcome.Gone, savedChats.add(id, exchange("Otra")))

        assertTrue(repository.chats.isEmpty())
    }

    @Test
    fun writesRunOneAtATimeInOrder() = runTest {
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate
        val first = async { savedChats.add(null, exchange("uno")) }
        val second = async { savedChats.add(null, exchange("dos")) }
        runCurrent()

        assertEquals(listOf("uno"), repository.started)

        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf("uno", "dos"), repository.finished)
        assertEquals(SaveOutcome.Saved(1), first.await())
        assertEquals(SaveOutcome.Saved(2), second.await())
    }

    @Test
    fun aWriteCompletesEvenIfTheCallerIsCancelled() = runTest {
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate
        val caller = launch { savedChats.add(null, exchange()) }
        runCurrent()

        caller.cancel()
        runCurrent()
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf("Pregunta inventada"), repository.finished)
    }

    @Test
    fun theSwitchIsReadInsideTheLockSoItsValueWhenTheWriteRunsDecides() = runTest {
        val gate = CompletableDeferred<Unit>()
        repository.gate = gate
        val first = async { savedChats.add(null, exchange("uno")) }
        runCurrent()
        val second = async { savedChats.add(null, exchange("dos")) }
        runCurrent()

        history.change(on = false)
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(SaveOutcome.Saved(1), first.await())
        assertEquals(SaveOutcome.NotSaved, second.await())
        assertEquals(listOf("uno"), repository.started)
    }

    @Test
    fun aFailureIsReturnedLoggedWithCodesOnlyAndDoesNotBlockTheNextWrite() = runTest {
        repository.failure = ErrorCode.DATA_DAMAGED

        val outcome = savedChats.add(null, exchange())

        assertEquals(SaveOutcome.Failed(ErrorCode.DATA_DAMAGED), outcome)
        val text = sink.entries.single().text
        assertTrue(text, text.contains("operation=add"))
        assertTrue(text, text.contains("DATA_DAMAGED"))
        assertFalse(text.contains("Texto secreto"))
        assertFalse(text.contains("Pregunta inventada"))

        repository.failure = null
        assertEquals(SaveOutcome.Saved(1), savedChats.add(null, exchange()))
    }

    @Test
    fun renamesAChatAndSaysWhenItIsGone() = runTest {
        val id = (savedChats.add(null, exchange()) as SaveOutcome.Saved).conversationId

        assertEquals(ChangeOutcome.Done, savedChats.rename(id, "Nombre"))
        assertEquals(ChangeOutcome.Gone, savedChats.rename(id + 1, "Nombre"))
    }

    @Test
    fun deletionsAreAnnounced() = runTest {
        val id = (savedChats.add(null, exchange()) as SaveOutcome.Saved).conversationId
        val seen = mutableListOf<Deletion>()
        val collector = launch { savedChats.deletions.collect { seen.add(it) } }
        runCurrent()

        assertEquals(ChangeOutcome.Done, savedChats.delete(id))
        assertEquals(ChangeOutcome.Done, savedChats.deleteAll())
        runCurrent()
        collector.cancel()

        assertEquals(listOf(Deletion.One(id), Deletion.All), seen)
    }

    @Test
    fun deletingAChatThatIsAlreadyGoneSaysGoneAndAnnouncesNothing() = runTest {
        val id = (savedChats.add(null, exchange()) as SaveOutcome.Saved).conversationId
        val seen = mutableListOf<Deletion>()
        val collector = launch { savedChats.deletions.collect { seen.add(it) } }
        runCurrent()

        assertEquals(ChangeOutcome.Gone, savedChats.delete(id + 1))
        runCurrent()
        collector.cancel()

        assertEquals(emptyList<Deletion>(), seen)
    }

    @Test
    fun aFailedDeletionKeepsEverythingAndAnnouncesNothing() = runTest {
        savedChats.add(null, exchange())
        repository.failure = ErrorCode.STORAGE
        val seen = mutableListOf<Deletion>()
        val collector = launch { savedChats.deletions.collect { seen.add(it) } }
        runCurrent()

        assertEquals(ChangeOutcome.Failed(ErrorCode.STORAGE), savedChats.delete(1))
        assertEquals(ChangeOutcome.Failed(ErrorCode.STORAGE), savedChats.deleteAll())
        runCurrent()
        collector.cancel()

        assertTrue(seen.isEmpty())
        assertEquals(1, repository.chats.size)
        assertFalse(sink.entries.any { it.text.contains("Texto secreto") })
    }
}
