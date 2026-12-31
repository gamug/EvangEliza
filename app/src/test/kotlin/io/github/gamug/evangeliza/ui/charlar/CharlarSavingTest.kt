package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.charlar.EffortAnswer
import io.github.gamug.evangeliza.domain.chats.ChatContent
import io.github.gamug.evangeliza.domain.chats.ChatMessage as SavedMessage
import io.github.gamug.evangeliza.domain.chats.MessageRole
import io.github.gamug.evangeliza.domain.chats.SavedExchange
import io.github.gamug.evangeliza.domain.provider.ChatAnswer
import io.github.gamug.evangeliza.domain.search.BuscarResult
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.domain.search.PassageTarget
import io.github.gamug.evangeliza.testing.versionInfo
import io.github.gamug.evangeliza.ui.navigation.CharlarArrival
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the open chat saves, when, and the notice when it cannot (WI-032, answers 62 to 74). */
@OptIn(ExperimentalCoroutinesApi::class)
class CharlarSavingTest : CharlarViewModelFixture() {
    private fun TestScope.asking(): CharlarViewModel {
        val viewModel = viewModel()
        viewModel.selectMode(EffortMode.BUSCAR_EN_DETALLE)
        return viewModel
    }

    private fun detalle(version: String, text: String = "Dios amó.", truncated: Boolean = false) =
        EffortAnswer.Detalle(
            versionInfo(version),
            checked,
            mapOf(43 to "Juan"),
            ChatAnswer(text, truncated)
        )

    private fun saved(conversation: Long = 1L): List<SavedMessage> =
        chats.messages[conversation].orEmpty()

    private fun CharlarViewModel.failure() = state.value.failure

    @Test
    fun aBuscarReplyIsSavedAsAChatWithTheModeAndTheVersionOfTheReply() = runTest {
        val viewModel = viewModel()

        send(viewModel, "luz")

        val version = viewModel.block().versionCode
        assertEquals(
            listOf(
                SavedMessage(0, MessageRole.USER, "luz"),
                SavedMessage(
                    1,
                    MessageRole.RESULTS,
                    ChatContent.WORDS,
                    version,
                    false,
                    listOf(item.id)
                )
            ),
            saved()
        )
        assertEquals("luz", chats.titles[1L])
        assertEquals(EffortMode.BUSCAR, chats.modes[1L])
    }

    @Test
    fun anAnswerIsSavedWithItsRawTextAndTheModeOfTheRunThatReplied() = runTest {
        router.answer = { _, version -> detalle(version.code, "Dios amó.", truncated = true) }
        val viewModel = asking()

        send(viewModel, "¿Qué es la fe?")

        val reply = saved().last()
        assertEquals(MessageRole.ASSISTANT, reply.role)
        assertEquals("Dios amó.", reply.content)
        assertTrue(reply.truncated)
        assertEquals(EffortMode.BUSCAR_EN_DETALLE, chats.modes[1L])
        assertEquals("¿Qué es la fe?", chats.titles[1L])
    }

    @Test
    fun emptyRepliesAndAMissingReferenceAreSaved() = runTest {
        val viewModel = viewModel()
        router.answer = { _, version -> EffortAnswer.Buscar(words(version, emptyList())) }
        send(viewModel, "uno")
        router.answer = { _, version -> EffortAnswer.Buscar(BuscarResult.TooManyWords(version)) }
        send(viewModel, "dos")
        router.answer = { _, _ -> EffortAnswer.NoVerses }
        send(viewModel, "tres")
        router.answer = { _, version ->
            EffortAnswer.Buscar(BuscarResult.MissingReference(version, PassageTarget(43, 99, null)))
        }
        send(viewModel, "Juan 99")

        assertEquals(
            listOf(
                MessageRole.USER to "uno",
                MessageRole.EMPTY to ChatContent.NO_RESULTS,
                MessageRole.USER to "dos",
                MessageRole.EMPTY to ChatContent.TOO_MANY_WORDS,
                MessageRole.USER to "tres",
                MessageRole.EMPTY to ChatContent.NO_VERSES,
                MessageRole.USER to "Juan 99"
            ),
            saved().map { it.role to it.content }
        )
        assertEquals(setOf(1L), chats.chats)
    }

    @Test
    fun failuresAndBannersAreNotSaved() = runTest {
        val viewModel = asking()
        router.answer = { _, _ -> EffortAnswer.Failed(ErrorCode.NETWORK) }
        send(viewModel, "uno")
        router.answer = { mode, _ -> EffortAnswer.Unavailable(mode) }
        send(viewModel, "dos")
        viewModel.selectMode(EffortMode.BUSCAR)
        router.answer = { _, version -> EffortAnswer.Buscar(BuscarResult.Failed(version)) }
        send(viewModel, "tres")

        assertTrue(chats.started.isEmpty())
        assertNull(viewModel.failure())
    }

    @Test
    fun aRetrySavesTheQuestionAndItsReplyAtTheirOriginalPositions() = runTest {
        router.answer = { _, _ -> EffortAnswer.Failed(ErrorCode.NETWORK) }
        val viewModel = asking()
        send(viewModel, "¿Qué es la fe?")
        assertTrue(chats.started.isEmpty())

        router.answer = { _, version -> detalle(version.code) }
        viewModel.retry(viewModel.block().id)
        advanceUntilIdle()

        assertEquals(listOf(0, 1), saved().map { it.position })
        assertEquals(MessageRole.ASSISTANT, saved().last().role)
    }

    @Test
    fun buscarSinConexionSavesTheQuestionInBuscarAtItsOriginalPlace() = runTest {
        val viewModel = asking()
        send(viewModel, "luz")
        assertTrue(chats.started.isEmpty())

        viewModel.useBuscar(viewModel.block().id)
        advanceUntilIdle()

        assertEquals(listOf(0, 1), saved().map { it.position })
        assertEquals(MessageRole.RESULTS, saved().last().role)
        assertEquals(EffortMode.BUSCAR, chats.modes[1L])
    }

    @Test
    fun aSwitchTurnedOffWhileTheAnswerIsAwaitedSavesNothing() = runTest {
        router.gate = CompletableDeferred()
        val viewModel = viewModel()
        send(viewModel, "luz")

        saveSwitch.change(on = false)
        router.gate?.complete(Unit)
        advanceUntilIdle()

        assertEquals(
            BlockBody.Cards(listOf(item), cutOff = false, limit = 15),
            viewModel.block().body
        )
        assertTrue(chats.started.isEmpty())
    }

    @Test
    fun twoQuickRepliesGoIntoOneChatInOrder() = runTest {
        val gate = CompletableDeferred<Unit>()
        chats.gate = gate
        val viewModel = viewModel()
        send(viewModel, "uno")
        send(viewModel, "dos")

        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(setOf(1L), chats.chats)
        assertEquals(listOf(0, 1, 2, 3), saved().map { it.position })
        assertEquals(listOf("uno", "dos"), chats.finished)
    }

    @Test
    fun aNewChatDuringARunSavesNothingEmptiesTheFieldAndKeepsCountingIds() = runTest {
        router.gate = CompletableDeferred()
        val viewModel = viewModel()
        send(viewModel, "luz")
        viewModel.onDraftChange("texto sin enviar")
        val arrivals = viewModel.state.value.arrivals

        viewModel.chat.newChat()
        router.gate?.complete(Unit)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(chats.started.isEmpty())
        assertTrue(state.messages.isEmpty())
        assertEquals("", state.draft)
        assertEquals(EffortMode.BUSCAR, state.mode)
        assertEquals(arrivals + 1, state.arrivals)
        assertEquals(false, state.busy)

        send(viewModel, "nueva")
        assertEquals(listOf(2, 3), viewModel.state.value.messages.map { it.id })
    }

    @Test
    fun anArrivalDuringARunSavesNothing() = runTest {
        router.gate = CompletableDeferred()
        val viewModel = viewModel()
        send(viewModel, "luz")

        viewModel.arrive(CharlarArrival(EffortMode.BUSCAR_EN_DETALLE, "Juan 3:16"))
        router.gate?.complete(Unit)
        advanceUntilIdle()

        assertTrue(chats.started.isEmpty())
        assertEquals("Juan 3:16", viewModel.state.value.draft)
    }

    @Test
    fun aSaveRunningWhenTheChatChangesGoesToTheOldChat() = runTest {
        val gate = CompletableDeferred<Unit>()
        chats.gate = gate
        val viewModel = viewModel()
        send(viewModel, "uno")
        viewModel.chat.newChat()
        send(viewModel, "dos")

        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(setOf(1L, 2L), chats.chats)
        assertEquals(
            listOf("uno"),
            saved(1L).filter {
                it.role == MessageRole.USER
            }.map { it.content }
        )
        assertEquals(
            listOf("dos"),
            saved(2L).filter {
                it.role == MessageRole.USER
            }.map { it.content }
        )
    }

    // deleting

    private fun TestScope.openedAndSaved(): CharlarViewModel {
        val viewModel = viewModel()
        send(viewModel, "luz")
        viewModel.onDraftChange("texto sin enviar")
        return viewModel
    }

    private fun exchangeInAnotherChat() = SavedExchange(
        "otro",
        EffortMode.BUSCAR,
        listOf(SavedMessage(0, MessageRole.USER, "otro"))
    )

    @Test
    fun deletingTheOpenChatStartsANewEmptyChatAndEmptiesTheField() = runTest {
        val viewModel = openedAndSaved()
        val arrivals = viewModel.state.value.arrivals

        savedChats.delete(1L)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertTrue(state.messages.isEmpty())
        assertEquals("", state.draft)
        assertEquals(arrivals + 1, state.arrivals)
    }

    @Test
    fun deletingAnotherChatChangesNothing() = runTest {
        val viewModel = openedAndSaved()
        savedChats.add(null, exchangeInAnotherChat())

        savedChats.delete(2L)
        advanceUntilIdle()

        assertEquals(2, viewModel.state.value.messages.size)
        assertEquals("texto sin enviar", viewModel.state.value.draft)
    }

    @Test
    fun deletingAllChatsStartsANewChat() = runTest {
        val viewModel = openedAndSaved()

        savedChats.deleteAll()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.messages.isEmpty())
        assertEquals("", viewModel.state.value.draft)
    }

    @Test
    fun deletingAllChatsKeepsAChatThatWasNeverSaved() = runTest {
        saveSwitch.change(on = false)
        val viewModel = openedAndSaved()

        savedChats.deleteAll()
        advanceUntilIdle()

        assertEquals(2, viewModel.state.value.messages.size)
        assertEquals("texto sin enviar", viewModel.state.value.draft)
    }

    @Test
    fun deletingAllChatsKeepsTheOpenChatWhenItIsStillStored() = runTest {
        val viewModel = openedAndSaved()
        val arrivals = viewModel.state.value.arrivals

        savedChats.deleteAll()
        chats.chats.add(1L)
        advanceUntilIdle()

        assertEquals(2, viewModel.state.value.messages.size)
        assertEquals("texto sin enviar", viewModel.state.value.draft)
        assertEquals(arrivals, viewModel.state.value.arrivals)
    }

    @Test
    fun aRunCancelledWithoutSuspendingShowsAndSavesNothing() = runTest {
        lateinit var viewModel: CharlarViewModel
        router.answer = { _, version ->
            viewModel.chat.newChat()
            EffortAnswer.Buscar(words(version))
        }
        viewModel = viewModel()

        send(viewModel, "luz")

        assertTrue(viewModel.state.value.messages.isEmpty())
        assertTrue(chats.started.isEmpty())
    }

    @Test
    fun deletingAllChatsDuringTheFirstSaveStartsANewChatOnceItIsStored() = runTest {
        val gate = CompletableDeferred<Unit>()
        chats.gate = gate
        val viewModel = viewModel()
        send(viewModel, "luz")
        launch { savedChats.deleteAll() }
        runCurrent()
        assertEquals(2, viewModel.state.value.messages.size)

        gate.complete(Unit)
        advanceUntilIdle()

        assertTrue(chats.chats.isEmpty())
        assertTrue(viewModel.state.value.messages.isEmpty())
    }

    @Test
    fun aChatThatIsGoneWhenItsNextReplyIsSavedStartsANewChat() = runTest {
        val viewModel = viewModel()
        send(viewModel, "uno")
        chats.chats.clear()

        send(viewModel, "dos")

        assertTrue(viewModel.state.value.messages.isEmpty())
        assertTrue(chats.chats.isEmpty())
    }

    // the notice

    @Test
    fun aFailedSaveShowsTheNoticeAndKeepsTheReply() = runTest {
        chats.failure = ErrorCode.STORAGE
        val viewModel = viewModel()

        send(viewModel, "luz")

        assertEquals(ChatFailure.Save(1), viewModel.failure())
        assertEquals(2, viewModel.state.value.messages.size)
        assertEquals(false, viewModel.state.value.busy)
    }

    @Test
    fun reintentarSavesTheMissingMessagesAndClosesTheNotice() = runTest {
        chats.failure = ErrorCode.STORAGE
        val viewModel = viewModel()
        send(viewModel, "luz")

        chats.failure = null
        viewModel.chat.retryFailure()
        advanceUntilIdle()

        assertNull(viewModel.failure())
        assertEquals(listOf(0, 1), saved().map { it.position })
    }

    @Test
    fun aRetryThatFailsAgainShowsTheNoticeAgain() = runTest {
        chats.failure = ErrorCode.STORAGE
        val viewModel = viewModel()
        send(viewModel, "luz")
        val first = viewModel.failure()

        viewModel.chat.retryFailure()
        advanceUntilIdle()

        assertNotNull(viewModel.failure())
        assertNotEquals(first, viewModel.failure())
    }

    @Test
    fun aLaterSaveThatSucceedsSavesTheMissingMessagesAndClosesTheNotice() = runTest {
        chats.failure = ErrorCode.STORAGE
        val viewModel = viewModel()
        send(viewModel, "uno")

        chats.failure = null
        send(viewModel, "dos")

        assertNull(viewModel.failure())
        assertEquals(listOf(0, 1, 2, 3), saved().map { it.position })
    }

    @Test
    fun theNoticeShowsAgainOnASecondFailure() = runTest {
        chats.failure = ErrorCode.STORAGE
        val viewModel = viewModel()
        send(viewModel, "uno")
        chats.failure = null
        send(viewModel, "dos")
        assertNull(viewModel.failure())

        chats.failure = ErrorCode.STORAGE
        send(viewModel, "tres")

        assertNotNull(viewModel.failure())
    }

    @Test
    fun reintentarAfterLeavingTheChatSavesIntoTheChatTheMessagesBelongTo() = runTest {
        chats.failure = ErrorCode.STORAGE
        val viewModel = viewModel()
        send(viewModel, "uno")
        chats.failure = null
        send(viewModel, "dos")
        chats.failure = ErrorCode.STORAGE
        send(viewModel, "tres")
        viewModel.chat.newChat()
        assertNotNull(viewModel.failure())

        chats.failure = null
        viewModel.chat.retryFailure()
        advanceUntilIdle()
        send(viewModel, "cuatro")

        assertNull(viewModel.failure())
        assertEquals(listOf(0, 1, 2, 3, 4, 5), saved(1L).map { it.position })
        assertEquals(
            listOf("cuatro"),
            saved(2L).filter {
                it.role == MessageRole.USER
            }.map { it.content }
        )
    }

    @Test
    fun dismissingTheNoticeKeepsTheMissingMessagesForTheNextSaveOfThatChat() = runTest {
        chats.failure = ErrorCode.STORAGE
        val viewModel = viewModel()
        send(viewModel, "uno")

        viewModel.chat.dismissFailure()
        assertNull(viewModel.failure())
        viewModel.chat.retryFailure()
        advanceUntilIdle()
        assertTrue(chats.finished.isEmpty())

        chats.failure = null
        send(viewModel, "dos")

        assertEquals(listOf(0, 1, 2, 3), saved().map { it.position })
    }

    @Test
    fun theNoticeStaysWhenTheChatChangesAndGoesWhenTheSwitchDropsTheMessages() = runTest {
        chats.failure = ErrorCode.STORAGE
        val viewModel = viewModel()
        send(viewModel, "uno")

        viewModel.chat.newChat()
        assertNotNull(viewModel.failure())

        saveSwitch.change(on = false)
        viewModel.chat.retryFailure()
        advanceUntilIdle()

        assertNull(viewModel.failure())
        assertTrue(chats.finished.isEmpty())
    }
}
