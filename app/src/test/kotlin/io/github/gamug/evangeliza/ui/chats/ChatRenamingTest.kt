package io.github.gamug.evangeliza.ui.chats

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.chats.HistorySetting
import io.github.gamug.evangeliza.domain.chats.SavedChats
import io.github.gamug.evangeliza.domain.chats.SavedConversation
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.testing.FakeChatRepository
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.MainDispatcherRule
import io.github.gamug.evangeliza.testing.RecordingLogSink
import java.time.ZoneId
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private val ZONE: ZoneId = ZoneId.of("America/Bogota")
private const val NOW = 1_000_000L

/** Renaming from the drawer (WI-032, answers 94 to 99). */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatRenamingTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeChatRepository()
    private val settings = FakeSettingsRepository()
    private val logger = RedactingLogger(RecordingLogSink())
    private val history = HistorySetting(settings, logger)
    private val saved = SavedChats(repository, history, logger) { NOW }

    // Made inside the test, after the rule has set the main dispatcher that the scope of the model takes.
    private val model by lazy {
        SavedChatsViewModel(repository, saved, history, { NOW }, { ZONE })
    }
    private val renaming get() = model.renaming
    private val state get() = model.state.value

    private fun seed(title: String) = repository.seed(title, EffortMode.BUSCAR, emptyList(), NOW)

    private fun chat(id: Long, title: String) =
        SavedConversation(id, title, EffortMode.BUSCAR, true, NOW, NOW)

    private fun TestScope.following(): Job =
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.follow() }

    private fun TestScope.titles(): List<String> {
        advanceUntilIdle()
        return (state.list as? SavedChatsList.Loaded)?.sections.orEmpty()
            .flatMap { s -> s.entries.map { it.title } }
    }

    private fun field(): TextFieldState = checkNotNull(state.renaming).field

    private fun type(text: String) = field().setTextAndPlaceCursorAtEnd(text)

    @Test
    fun startingOpensTheFieldWithTheNameAndTheCursorAtTheEnd() = runTest {
        val id = seed("uno")

        renaming.start(chat(id, "uno"))

        val session = checkNotNull(state.renaming)
        assertEquals(id, session.id)
        assertEquals("uno", session.field.text.toString())
        assertEquals(3, session.field.selection.start)
        assertEquals(3, session.field.selection.end)
        assertFalse(session.saving)
        assertEquals(DeleteTarget.One(id, "uno"), state.opener)
    }

    @Test
    fun onlyOneChatIsRenamedAtATimeAndTheNewestReplacesTheOldOne() = runTest {
        val one = seed("uno")
        val two = seed("dos")
        renaming.start(chat(one, "uno"))
        type("cambiado sin guardar")

        renaming.start(chat(two, "dos"))

        assertEquals(two, state.renaming?.id)
        assertEquals("dos", field().text.toString())
    }

    @Test
    fun savingWritesTheNameOnOneLineClosesTheFieldAndReadsTheListAgain() = runTest {
        val id = seed("uno")
        seed("dos")
        following()
        advanceUntilIdle()
        renaming.start(chat(id, "uno"))
        type("  nuevo\n nombre  ")

        renaming.save()
        advanceUntilIdle()

        assertEquals("nuevo nombre", repository.titles[id])
        assertNull(state.renaming)
        assertNull(state.failure)
        assertTrue(titles().contains("nuevo nombre"))
        assertTrue(state.focusTick > 0)
    }

    @Test
    fun theChatDoesNotMoveInTheList() = runTest {
        val id = seed("uno")
        seed("dos")
        following()
        advanceUntilIdle()
        val before = titles().map { if (it == "uno") "nuevo" else it }

        renaming.start(chat(id, "uno"))
        type("nuevo")
        renaming.save()
        advanceUntilIdle()

        assertEquals(before, titles())
    }

    @Test
    fun theSameNameClosesTheFieldWithNoWrite() = runTest {
        val id = seed("uno")
        following()
        advanceUntilIdle()
        val reads = repository.listed
        renaming.start(chat(id, "uno"))
        type("  uno ")

        renaming.save()
        advanceUntilIdle()

        assertNull(state.renaming)
        assertEquals(0, repository.renameCalls)
        assertEquals(reads, repository.listed)
    }

    @Test
    fun anEmptyNameWritesNothingAndKeepsTheFieldOpen() = runTest {
        val id = seed("uno")
        renaming.start(chat(id, "uno"))
        type(" \n ")

        renaming.save()
        advanceUntilIdle()

        assertNotNull(state.renaming)
        assertEquals(0, repository.renameCalls)
        assertFalse(state.renaming.canSave())
    }

    @Test
    fun theFieldCanBeSavedOnlyWithAnotherNonEmptyName() = runTest {
        val id = seed("uno")
        renaming.start(chat(id, "uno"))
        assertTrue(state.renaming.canSave())

        type("")
        assertFalse(state.renaming.canSave())
        type("dos")
        assertTrue(state.renaming.canSave())
        assertFalse(null.canSave())
    }

    @Test
    fun whileSavingTheFieldStaysAndASecondSaveWritesOnce() = runTest {
        val id = seed("uno")
        following()
        advanceUntilIdle()
        repository.renameGate = CompletableDeferred()
        renaming.start(chat(id, "uno"))
        type("dos")

        renaming.save()
        renaming.save()
        renaming.cancel()
        advanceUntilIdle()

        assertTrue(state.renaming?.saving == true)
        assertFalse(state.renaming.canSave())
        repository.renameGate?.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, repository.renameCalls)
        assertNull(state.renaming)
    }

    @Test
    fun startingAnotherChatWhileSavingIsIgnoredAndTheWriteRunsOnce() = runTest {
        val one = seed("uno")
        val two = seed("dos")
        repository.renameGate = CompletableDeferred()
        renaming.start(chat(one, "uno"))
        type("nuevo")
        renaming.save()
        advanceUntilIdle()
        val session = checkNotNull(state.renaming)

        renaming.start(chat(two, "dos"))
        advanceUntilIdle()

        assertTrue(session === state.renaming)
        assertEquals(one, state.renaming?.id)
        assertEquals("nuevo", field().text.toString())
        assertTrue(state.renaming?.saving == true)
        repository.renameGate?.complete(Unit)
        advanceUntilIdle()
        assertEquals(1, repository.renameCalls)
        assertEquals("nuevo", repository.titles[one])
        assertEquals("dos", repository.titles[two])
    }

    @Test
    fun aFailureKeepsTheFieldWithWhatWasTypedAndReintentarSavesTheCurrentText() = runTest {
        val id = seed("uno")
        following()
        advanceUntilIdle()
        repository.failure = ErrorCode.STORAGE
        renaming.start(chat(id, "uno"))
        type("dos")

        renaming.save()
        advanceUntilIdle()

        assertEquals(RenameFailure(attempt = 1), state.failure)
        assertEquals("dos", field().text.toString())
        assertFalse(state.renaming?.saving == true)
        assertEquals("uno", repository.titles[id])

        type("tres")
        repository.failure = null
        model.retry()
        advanceUntilIdle()

        assertEquals("tres", repository.titles[id])
        assertNull(state.renaming)
        assertNull(state.failure)
    }

    @Test
    fun aSecondFailureShowsAgainWithANewAttempt() = runTest {
        val id = seed("uno")
        repository.failure = ErrorCode.STORAGE
        renaming.start(chat(id, "uno"))
        type("dos")
        renaming.save()
        advanceUntilIdle()

        model.retry()
        advanceUntilIdle()

        assertEquals(RenameFailure(attempt = 2), state.failure)
    }

    @Test
    fun aChatThatIsGoneClosesTheFieldReadsTheListAndShowsNoNotice() = runTest {
        val id = seed("uno")
        seed("dos")
        following()
        advanceUntilIdle()
        repository.chats.remove(id)
        renaming.start(chat(id, "uno"))
        type("nuevo")

        renaming.save()
        advanceUntilIdle()

        assertNull(state.renaming)
        assertNull(state.failure)
        assertEquals(listOf("dos"), titles())
    }

    @Test
    fun cancelDiscardsTheTextAndBringsTheFocusBack() = runTest {
        val id = seed("uno")
        renaming.start(chat(id, "uno"))
        type("dos")

        renaming.cancel()

        assertNull(state.renaming)
        assertEquals("uno", repository.titles[id])
        assertTrue(state.focusTick > 0)
    }

    @Test
    fun leavingDiscardsTheTextSilentlyAndForgetsTheOpener() = runTest {
        val id = seed("uno")
        renaming.start(chat(id, "uno"))
        type("dos")

        renaming.leave()

        assertNull(state.renaming)
        assertNull(state.failure)
        assertEquals(0, repository.renameCalls)
    }

    @Test
    fun aRenameThatFailsAfterTheDrawerClosedShowsNoNotice() = runTest {
        val id = seed("uno")
        repository.renameGate = CompletableDeferred()
        repository.failure = ErrorCode.STORAGE
        renaming.start(chat(id, "uno"))
        type("dos")
        renaming.save()
        advanceUntilIdle()

        renaming.leave()
        repository.renameGate?.complete(Unit)
        advanceUntilIdle()

        assertNull(state.failure)
        assertNull(state.renaming)
    }

    @Test
    fun anOldOutcomeDoesNotTouchANewSessionOfTheSameChat() = runTest {
        val id = seed("uno")
        repository.renameGate = CompletableDeferred()
        renaming.start(chat(id, "uno"))
        type("dos")
        renaming.save()
        advanceUntilIdle()
        renaming.leave()
        renaming.start(chat(id, "uno"))
        val second = checkNotNull(state.renaming)
        type("tres")

        repository.renameGate?.complete(Unit)
        advanceUntilIdle()

        assertTrue(second === state.renaming)
        assertFalse(state.renaming?.saving == true)
        assertEquals("tres", second.field.text.toString())
        assertEquals(0, state.focusTick)
    }

    @Test
    fun anOldFailureDoesNotShowOnANewSessionOfTheSameChat() = runTest {
        val id = seed("uno")
        repository.renameGate = CompletableDeferred()
        repository.failure = ErrorCode.STORAGE
        renaming.start(chat(id, "uno"))
        type("dos")
        renaming.save()
        advanceUntilIdle()
        renaming.leave()
        renaming.start(chat(id, "uno"))
        val second = checkNotNull(state.renaming)

        repository.renameGate?.complete(Unit)
        advanceUntilIdle()

        assertNull(state.failure)
        assertTrue(second === state.renaming)
    }

    @Test
    fun theNewestFailureReplacesTheOldOneAndASuccessClearsOnlyItsOwnKind() = runTest {
        val id = seed("uno")
        following()
        advanceUntilIdle()
        repository.failure = ErrorCode.STORAGE
        renaming.start(chat(id, "uno"))
        type("dos")
        renaming.save()
        advanceUntilIdle()
        settings.failWrites = true
        model.setSaving(false)
        advanceUntilIdle()
        assertTrue(state.failure is SwitchFailure)

        settings.failWrites = false
        repository.failure = null
        renaming.save()
        advanceUntilIdle()

        assertTrue(state.failure is SwitchFailure)
    }

    @Test
    fun aFailedRenameReplacesAStoredSwitchNotice() = runTest {
        val id = seed("uno")
        settings.failWrites = true
        model.setSaving(false)
        advanceUntilIdle()
        repository.failure = ErrorCode.STORAGE
        renaming.start(chat(id, "uno"))
        type("dos")

        renaming.save()
        advanceUntilIdle()

        assertTrue(state.failure is RenameFailure)
    }
}
