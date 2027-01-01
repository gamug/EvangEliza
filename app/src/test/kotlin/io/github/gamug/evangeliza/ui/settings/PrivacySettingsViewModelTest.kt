package io.github.gamug.evangeliza.ui.settings

import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.chats.Deletion
import io.github.gamug.evangeliza.domain.chats.HistorySetting
import io.github.gamug.evangeliza.domain.chats.SavedChats
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.testing.FakeChatRepository
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.MainDispatcherRule
import io.github.gamug.evangeliza.testing.RecordingLogSink
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val NOW = 1_000_000L

/** S-22, Ajustes > Privacidad: the switch, the count and Borrar todo (WI-032, AC-FR034-01, AC-FR035-01/03). */
@OptIn(ExperimentalCoroutinesApi::class)
class PrivacySettingsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeChatRepository()
    private val settings = FakeSettingsRepository()
    private val logger = RedactingLogger(RecordingLogSink())
    private val history = HistorySetting(settings, logger)
    private val saved = SavedChats(repository, history, logger) { NOW }

    // Made inside the test, after the rule has set the main dispatcher that the scope of the model takes.
    private val model by lazy { PrivacySettingsViewModel(repository, saved, history) }
    private val state get() = model.state.value

    private fun seed(count: Int) = repeat(count) {
        repository.seed("chat $it", EffortMode.BUSCAR, emptyList(), NOW)
    }

    private fun TestScope.following(): Job =
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.follow() }

    private fun TestScope.events(): List<PrivacyEvent> {
        val seen = mutableListOf<PrivacyEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            model.events.collect { seen.add(it) }
        }
        return seen
    }

    @Test
    fun theCountIsReadWhenTheScreenStartsAndOnlyAChatMakesBorrarTodoWork() = runTest {
        assertEquals(PrivacyChats.Reading, state.chats)
        assertFalse(state.canDelete)
        seed(3)

        following()
        advanceUntilIdle()

        assertEquals(PrivacyChats.Counted(3), state.chats)
        assertTrue(state.canDelete)
    }

    @Test
    fun noChatsLeavesBorrarTodoOff() = runTest {
        following()
        advanceUntilIdle()

        assertEquals(PrivacyChats.Counted(0), state.chats)
        assertFalse(state.canDelete)
        model.ask()
        assertFalse(state.asking)
    }

    @Test
    fun aFailedReadShowsNoCountAndLeavesBorrarTodoOff() = runTest {
        seed(2)
        repository.failList = ErrorCode.STORAGE

        following()
        advanceUntilIdle()

        assertEquals(PrivacyChats.Failed, state.chats)
        assertFalse(state.canDelete)
        model.ask()
        assertFalse(state.asking)
    }

    @Test
    fun theCountFollowsEachStoredWrite() = runTest {
        seed(1)
        following()
        advanceUntilIdle()
        assertEquals(PrivacyChats.Counted(1), state.chats)

        repository.seed("otro", EffortMode.BUSCAR, emptyList(), NOW)
        saved.rename(1L, "nuevo nombre")
        advanceUntilIdle()

        assertEquals(PrivacyChats.Counted(2), state.chats)
    }

    @Test
    fun askingOpensTheQuestionAndCancelClosesItWithoutDeleting() = runTest {
        seed(2)
        following()
        advanceUntilIdle()

        model.ask()
        assertTrue(state.asking)
        model.cancel()

        assertFalse(state.asking)
        assertEquals(0, repository.deleteCalls)
        assertEquals(PrivacyChats.Counted(2), state.chats)
    }

    @Test
    fun confirmingDeletesEveryChatAnnouncesItAndTellsTheOpenChat() = runTest {
        seed(3)
        following()
        advanceUntilIdle()
        val seen = events()
        val deletions = mutableListOf<Deletion>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            saved.deletions.collect { deletions.add(it) }
        }
        model.ask()

        model.confirm()
        advanceUntilIdle()

        assertEquals(PrivacyChats.Counted(0), state.chats)
        assertFalse(state.asking)
        assertFalse(state.deleting)
        assertEquals(listOf<PrivacyEvent>(PrivacyEvent.Deleted), seen)
        // The chat that is open in Charlar listens to this: it starts a new, empty chat.
        assertEquals(listOf<Deletion>(Deletion.All), deletions)
    }

    @Test
    fun theDialogStaysWithItsButtonsOffWhileTheDeletionRuns() = runTest {
        seed(2)
        following()
        advanceUntilIdle()
        repository.deleteGate = CompletableDeferred()
        model.ask()

        model.confirm()
        advanceUntilIdle()
        model.cancel()
        model.confirm()
        advanceUntilIdle()

        assertTrue(state.asking)
        assertTrue(state.deleting)
        assertFalse(state.canDelete)
        assertEquals(1, repository.deleteCalls)

        repository.deleteGate?.complete(Unit)
        advanceUntilIdle()

        assertFalse(state.asking)
        assertFalse(state.deleting)
    }

    @Test
    fun aFailedDeletionKeepsEveryChatShowsTheNoticeAndRetryDeletesWithoutAsking() = runTest {
        seed(3)
        following()
        advanceUntilIdle()
        val seen = events()
        repository.failure = ErrorCode.STORAGE
        model.ask()

        model.confirm()
        advanceUntilIdle()

        assertEquals(listOf<PrivacyEvent>(PrivacyEvent.DeleteFailed), seen)
        assertFalse(state.asking)
        assertFalse(state.deleting)
        assertEquals(PrivacyChats.Counted(3), state.chats)
        assertTrue(state.canDelete)

        repository.failure = null
        model.retry()
        advanceUntilIdle()

        assertEquals(PrivacyChats.Counted(0), state.chats)
        assertEquals(listOf(PrivacyEvent.DeleteFailed, PrivacyEvent.Deleted), seen)
        assertFalse(state.asking)
    }

    @Test
    fun theSwitchStartsOnAndShowsOffWhenItCannotBeRead() = runTest {
        assertTrue(state.saving)
        settings.failReads = true

        following()
        advanceUntilIdle()

        assertFalse(state.saving)
    }

    @Test
    fun changingTheSwitchStoresItAndKeepsTheChats() = runTest {
        seed(2)
        following()
        advanceUntilIdle()

        model.setSaving(false)
        advanceUntilIdle()

        assertFalse(state.saving)
        assertEquals("off", settings.stored["chat.save_history"])
        assertEquals(PrivacyChats.Counted(2), state.chats)
        assertFalse(state.asking)
    }

    @Test
    fun aSwitchThatCannotBeStoredKeepsItsValueAndRetryRepeatsTheChange() = runTest {
        following()
        advanceUntilIdle()
        val seen = events()
        settings.failWrites = true

        model.setSaving(false)
        advanceUntilIdle()

        assertTrue(state.saving)
        assertEquals(listOf<PrivacyEvent>(PrivacyEvent.SaveFailed), seen)

        settings.failWrites = false
        model.retry()
        advanceUntilIdle()

        assertFalse(state.saving)
    }
}
