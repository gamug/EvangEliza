package io.github.gamug.evangeliza.ui.chats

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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private val ZONE: ZoneId = ZoneId.of("America/Bogota")
private const val NOW = 1_000_000L
private const val LIMIT = 80

/** Deleting from the drawer: the question, the wait, the end and the failure (WI-032, answers 86 to 93). */
@OptIn(ExperimentalCoroutinesApi::class)
class ChatDeletionTest {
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
    private val deletion get() = model.deletion
    private val state get() = model.state.value

    private fun seed(title: String) = repository.seed(title, EffortMode.BUSCAR, emptyList(), NOW)

    private fun TestScope.following(): Job =
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { model.follow() }

    private fun titles(): List<String> =
        (state.list as? SavedChatsList.Loaded)?.sections.orEmpty().flatMap { s ->
            s.entries.map { it.title }
        }

    @Test
    fun askingKeepsTheTargetAndCancelClosesTheDialog() = runTest {
        val id = seed("uno")

        deletion.ask(DeleteTarget.One(id, "uno"))
        assertEquals(DeleteTarget.One(id, "uno"), state.asking)
        assertFalse(state.deleting)

        deletion.cancel()
        assertNull(state.asking)
        assertTrue(repository.chats.contains(id))
    }

    @Test
    fun theDialogStaysOpenWithTheButtonsOffUntilTheDeletionEnds() = runTest {
        val id = seed("uno")
        following()
        advanceUntilIdle()
        repository.deleteGate = CompletableDeferred()
        deletion.ask(DeleteTarget.One(id, "uno"))

        deletion.confirm()
        advanceUntilIdle()

        assertEquals(DeleteTarget.One(id, "uno"), state.asking)
        assertTrue(state.deleting)
        deletion.cancel()
        assertEquals(DeleteTarget.One(id, "uno"), state.asking)
        deletion.ask(DeleteTarget.All)
        assertEquals(DeleteTarget.One(id, "uno"), state.asking)

        repository.deleteGate?.complete(Unit)
        advanceUntilIdle()

        assertNull(state.asking)
        assertFalse(state.deleting)
    }

    @Test
    fun deletingOneChatKeepsTheOthersReadsTheListAndAnnouncesIt() = runTest {
        val gone = seed("uno")
        seed("dos")
        following()
        advanceUntilIdle()
        deletion.ask(DeleteTarget.One(gone, "uno"))

        deletion.confirm()
        advanceUntilIdle()

        assertEquals(listOf("dos"), titles())
        assertEquals(false, state.announcement?.all)
        assertNull(state.asking)
        assertNull(state.failure)
    }

    @Test
    fun deletingAllChatsEmptiesTheListAndAnnouncesAllOfThem() = runTest {
        seed("uno")
        seed("dos")
        following()
        advanceUntilIdle()
        deletion.ask(DeleteTarget.All)

        deletion.confirm()
        advanceUntilIdle()

        assertEquals(SavedChatsList.Empty, state.list)
        assertEquals(true, state.announcement?.all)
    }

    @Test
    fun aChatThatWasAlreadyGoneCountsAsDeletedAndTheListIsReadAgain() = runTest {
        val gone = seed("uno")
        seed("dos")
        following()
        advanceUntilIdle()
        repository.chats.remove(gone)
        val reads = repository.listed
        deletion.ask(DeleteTarget.One(gone, "uno"))

        deletion.confirm()
        advanceUntilIdle()

        assertTrue(repository.listed > reads)
        assertEquals(listOf("dos"), titles())
        assertEquals(false, state.announcement?.all)
        assertNull(state.failure)
    }

    @Test
    fun aFailureClosesTheDialogKeepsEveryRowAndShowsTheNotice() = runTest {
        val id = seed("uno")
        following()
        advanceUntilIdle()
        repository.failure = ErrorCode.STORAGE
        deletion.ask(DeleteTarget.One(id, "uno"))

        deletion.confirm()
        advanceUntilIdle()

        assertEquals(DeleteFailure(DeleteTarget.One(id, "uno"), attempt = 1), state.failure)
        assertNull(state.asking)
        assertFalse(state.deleting)
        assertNull(state.announcement)
        assertEquals(listOf("uno"), titles())
    }

    @Test
    fun reintentarRepeatsTheSameDeletionWithoutAskingAgain() = runTest {
        val id = seed("uno")
        following()
        advanceUntilIdle()
        repository.failure = ErrorCode.STORAGE
        deletion.ask(DeleteTarget.One(id, "uno"))
        deletion.confirm()
        advanceUntilIdle()

        model.retry()
        advanceUntilIdle()
        assertEquals(DeleteFailure(DeleteTarget.One(id, "uno"), attempt = 2), state.failure)
        assertNull(state.asking)

        repository.failure = null
        model.retry()
        advanceUntilIdle()

        assertNull(state.failure)
        assertNull(state.asking)
        assertEquals(SavedChatsList.Empty, state.list)
        assertEquals(false, state.announcement?.all)
    }

    @Test
    fun aRetryOfBorrarTodoDeletesAllChatsAgain() = runTest {
        seed("uno")
        seed("dos")
        following()
        advanceUntilIdle()
        repository.failure = ErrorCode.STORAGE
        deletion.ask(DeleteTarget.All)
        deletion.confirm()
        advanceUntilIdle()
        assertEquals(DeleteFailure(DeleteTarget.All, attempt = 1), state.failure)

        repository.failure = null
        model.retry()
        advanceUntilIdle()

        assertEquals(SavedChatsList.Empty, state.list)
        assertEquals(true, state.announcement?.all)
    }

    @Test
    fun aRetryWithNoFailureDoesNothing() = runTest {
        seed("uno")
        following()
        advanceUntilIdle()

        model.retry()
        advanceUntilIdle()

        assertEquals(listOf("uno"), titles())
        assertNull(state.announcement)
    }

    @Test
    fun theNewestFailureReplacesTheOneBeforeAndASuccessClearsOnlyItsOwnKind() = runTest {
        val id = seed("uno")
        following()
        advanceUntilIdle()
        repository.failure = ErrorCode.STORAGE
        deletion.ask(DeleteTarget.One(id, "uno"))
        deletion.confirm()
        advanceUntilIdle()
        settings.failWrites = true

        model.setSaving(false)
        advanceUntilIdle()
        assertTrue(state.failure is SwitchFailure)

        settings.failWrites = false
        repository.failure = null
        deletion.ask(DeleteTarget.One(id, "uno"))
        deletion.confirm()
        advanceUntilIdle()

        // The switch notice is not of the kind that the deletion clears.
        assertTrue(state.failure is SwitchFailure)
        model.dismissFailure()
        assertNull(state.failure)
    }

    @Test
    fun aSwitchThatIsStoredKeepsTheNoticeOfAFailedDeletion() = runTest {
        val id = seed("uno")
        following()
        advanceUntilIdle()
        repository.failure = ErrorCode.STORAGE
        deletion.ask(DeleteTarget.One(id, "uno"))
        deletion.confirm()
        advanceUntilIdle()

        model.setSaving(false)
        advanceUntilIdle()

        assertTrue(state.failure is DeleteFailure)
    }

    @Test
    fun leavingClosesTheDialogAndForgetsTheOpener() = runTest {
        val id = seed("uno")
        deletion.ask(DeleteTarget.One(id, "uno"))
        assertEquals(DeleteTarget.One(id, "uno"), state.opener)

        deletion.leave()

        assertNull(state.asking)
        assertNull(state.opener)
    }

    @Test
    fun leavingForgetsTheAnnouncementOfADeletionThatEnded() = runTest {
        val id = seed("uno")
        following()
        advanceUntilIdle()
        deletion.ask(DeleteTarget.One(id, "uno"))
        deletion.confirm()
        advanceUntilIdle()
        assertTrue(state.announcement != null)

        deletion.leave()

        assertNull(state.announcement)
    }

    @Test
    fun cancelKeepsTheOpenerSoTheFocusCanReturnToIt() = runTest {
        val id = seed("uno")

        deletion.ask(DeleteTarget.One(id, "uno"))
        deletion.cancel()

        assertNull(state.asking)
        assertEquals(DeleteTarget.One(id, "uno"), state.opener)
    }

    @Test
    fun theOpenerFocusIsArmedFromTheStateAndTurnsOffWhenItIsGone() {
        val focus = OpenerFocus()

        focus.arm(DeleteTarget.One(7L, "uno"))
        assertEquals(7L, focus.armed)
        focus.arm(DeleteTarget.All)
        assertEquals(OpenerFocus.ALL, focus.armed)
        focus.arm(null)
        assertNull(focus.armed)
    }

    @Test
    fun aDeletionThatEndsAfterTheDrawerClosedIsNotAnnouncedNorOnReopening() = runTest {
        val id = seed("uno")
        following()
        advanceUntilIdle()
        repository.deleteGate = CompletableDeferred()
        deletion.ask(DeleteTarget.One(id, "uno"))
        deletion.confirm()
        advanceUntilIdle()

        deletion.leave()
        repository.deleteGate?.complete(Unit)
        advanceUntilIdle()

        assertFalse(state.deleting)
        assertNull(state.asking)
        assertNull(state.announcement)
        assertEquals(emptyList<String>(), titles())

        // The drawer opens again and a later deletion is announced as usual.
        val other = seed("dos")
        repository.deleteGate = null
        deletion.ask(DeleteTarget.One(other, "dos"))
        assertNull(state.announcement)
        deletion.confirm()
        advanceUntilIdle()
        assertEquals(false, state.announcement?.all)
    }

    @Test
    fun aSecondConfirmOrRetryWhileDeletingRunsTheDeletionOnce() = runTest {
        val id = seed("uno")
        following()
        advanceUntilIdle()
        repository.deleteGate = CompletableDeferred()
        deletion.ask(DeleteTarget.One(id, "uno"))

        deletion.confirm()
        deletion.confirm()
        deletion.retry()
        advanceUntilIdle()
        repository.deleteGate?.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, repository.deleteCalls)
    }

    @Test
    fun anAskThatIsIgnoredWhileDeletingDoesNotStartANewSession() = runTest {
        val id = seed("uno")
        following()
        advanceUntilIdle()
        repository.deleteGate = CompletableDeferred()
        deletion.ask(DeleteTarget.One(id, "uno"))
        deletion.confirm()
        advanceUntilIdle()

        deletion.leave()
        deletion.ask(DeleteTarget.All)
        repository.deleteGate?.complete(Unit)
        advanceUntilIdle()

        assertNull(state.announcement)
        assertNull(state.asking)
    }

    @Test
    fun aDeletionThatFailsAfterTheDrawerClosedShowsNoNoticeOnReopening() = runTest {
        val id = seed("uno")
        following()
        advanceUntilIdle()
        repository.deleteGate = CompletableDeferred()
        repository.failure = ErrorCode.STORAGE
        deletion.ask(DeleteTarget.One(id, "uno"))
        deletion.confirm()
        advanceUntilIdle()

        deletion.leave()
        repository.deleteGate?.complete(Unit)
        advanceUntilIdle()

        assertNull(state.failure)
        assertNull(state.asking)
        assertFalse(state.deleting)
        assertEquals(listOf("uno"), titles())

        deletion.ask(DeleteTarget.All)
        assertNull(state.failure)
    }

    private fun startRenaming(id: Long, title: String) =
        model.renaming.start(SavedConversation(id, title, EffortMode.BUSCAR, true, NOW, NOW))

    @Test
    fun deletingTheChatThatIsRenamedEndsTheRenameAndForgetsTheOpener() = runTest {
        val id = seed("uno")
        seed("dos")
        following()
        advanceUntilIdle()
        startRenaming(id, "uno")

        deletion.ask(DeleteTarget.One(id, "uno"))
        deletion.confirm()
        advanceUntilIdle()

        assertNull(state.renaming)
        assertNull(state.opener)
    }

    @Test
    fun deletingAnotherChatKeepsTheRename() = runTest {
        val id = seed("uno")
        val other = seed("dos")
        following()
        advanceUntilIdle()
        startRenaming(id, "uno")

        deletion.ask(DeleteTarget.One(other, "dos"))
        deletion.confirm()
        advanceUntilIdle()

        assertEquals(id, state.renaming?.id)
    }

    @Test
    fun deletingAllChatsEndsTheRename() = runTest {
        val id = seed("uno")
        following()
        advanceUntilIdle()
        startRenaming(id, "uno")

        deletion.ask(DeleteTarget.All)
        deletion.confirm()
        advanceUntilIdle()

        assertNull(state.renaming)
        assertNull(state.opener)
    }

    @Test
    fun aChatThatWasAlreadyGoneEndsItsRenameToo() = runTest {
        val id = seed("uno")
        following()
        advanceUntilIdle()
        startRenaming(id, "uno")
        repository.chats.remove(id)

        deletion.ask(DeleteTarget.One(id, "uno"))
        deletion.confirm()
        advanceUntilIdle()

        assertNull(state.renaming)
    }

    @Test
    fun aFailedDeletionKeepsTheRename() = runTest {
        val id = seed("uno")
        following()
        advanceUntilIdle()
        startRenaming(id, "uno")
        repository.failure = ErrorCode.STORAGE

        deletion.ask(DeleteTarget.One(id, "uno"))
        deletion.confirm()
        advanceUntilIdle()

        assertEquals(id, state.renaming?.id)
    }

    @Test
    fun aFailedDeletionReplacesAStoredSwitchNoticeAndTheNewestComesFirst() = runTest {
        val id = seed("uno")
        following()
        advanceUntilIdle()
        settings.failWrites = true
        model.setSaving(false)
        advanceUntilIdle()
        assertTrue(state.failure is SwitchFailure)
        repository.failure = ErrorCode.STORAGE

        deletion.ask(DeleteTarget.One(id, "uno"))
        deletion.confirm()
        advanceUntilIdle()

        assertTrue(state.failure is DeleteFailure)
    }

    @Test
    fun theCountComesFromTheLoadedListAndAnythingElseIsZero() = runTest {
        seed("uno")
        seed("dos")
        assertEquals(0, state.list.chatCount())

        following()
        advanceUntilIdle()

        assertEquals(2, state.list.chatCount())
        assertEquals(0, SavedChatsList.Empty.chatCount())
    }

    @Test
    fun aLongNameIsCutAtEightyCharactersWithAnEllipsis() {
        val long = "a".repeat(LIMIT + 20)

        assertEquals("a".repeat(LIMIT) + "…", long.cutForDialog())
        assertEquals("a".repeat(LIMIT), "a".repeat(LIMIT).cutForDialog())
        assertEquals("corto", "corto".cutForDialog())
    }

    @Test
    fun aCutNeverSplitsASurrogatePair() {
        val emoji = "\uD83D\uDE00"
        val name = "a".repeat(LIMIT - 1) + emoji + "bbb"

        assertEquals("a".repeat(LIMIT - 1) + "…", name.cutForDialog())
    }
}
