package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.charlar.EffortAnswer
import io.github.gamug.evangeliza.domain.chats.ChatContent
import io.github.gamug.evangeliza.domain.chats.ChatMessage as SavedMessage
import io.github.gamug.evangeliza.domain.chats.MessageRole
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.testing.versionInfo
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private val FIRST_VERSE = VerseId(43, 3, 1)

/** Opening a saved chat in Charlar: what it shows, what it keeps and what it cancels (WI-032, answers 71, 75, 76). */
@OptIn(ExperimentalCoroutinesApi::class)
class CharlarReopeningTest : CharlarViewModelFixture() {
    private val firstItem = item.copy(
        id = FIRST_VERSE,
        reference = "Juan 3:1",
        text = "Frase inventada 1",
        marks = emptyList()
    )

    private fun seedChat(
        question: String = "luz",
        mode: EffortMode = EffortMode.BUSCAR,
        version: String = RVG
    ): Long = chats.seed(
        question,
        mode,
        listOf(
            SavedMessage(0, MessageRole.USER, question),
            SavedMessage(
                1,
                MessageRole.RESULTS,
                ChatContent.WORDS,
                version,
                verses = listOf(FIRST_VERSE)
            )
        )
    )

    private fun TestScope.opened(): CharlarViewModel {
        router.answer = { _, version ->
            EffortAnswer.Buscar(words(version, listOf(firstItem)))
        }
        return viewModel()
    }

    private fun TestScope.open(viewModel: CharlarViewModel, id: Long) {
        viewModel.chat.open(id)
        advanceUntilIdle()
    }

    private fun CharlarViewModel.texts() =
        state.value.messages.filterIsInstance<ChatMessage.Query>().map { it.text }

    @Test
    fun openingShowsTheSavedMessagesWithoutAskingTheRouterOrOpeningAPassage() = runTest {
        val viewModel = opened()
        val seen = events(viewModel)
        val id = seedChat()

        open(viewModel, id)

        val labelled = versionInfo(RVG)
        assertEquals(
            listOf(
                ChatMessage.Query(0, "luz", EffortMode.BUSCAR),
                ChatMessage.Block(
                    1,
                    0,
                    labelled.code,
                    labelled.name,
                    BlockBody.Cards(listOf(firstItem), cutOff = false, limit = 1)
                )
            ),
            viewModel.state.value.messages
        )
        assertTrue(router.calls.isEmpty())
        assertTrue(seen.none { it is CharlarEvent.OpenPassage })
        assertTrue(seen.any { it is CharlarEvent.ChatOpened })
        assertEquals(1, viewModel.state.value.openings)
    }

    @Test
    fun openingEmptiesTheFieldClosesTheSheetAndRestoresTheMode() = runTest {
        val viewModel = opened()
        viewModel.onDraftChange("algo sin enviar")
        val id = seedChat(mode = EffortMode.BUSCAR_EN_DETALLE)

        open(viewModel, id)

        assertEquals("", viewModel.state.value.draft)
        assertNull(viewModel.state.value.sheet)
        assertEquals(EffortMode.BUSCAR_EN_DETALLE, viewModel.state.value.mode)
        assertEquals(1, viewModel.state.value.arrivals)
    }

    @Test
    fun aModeThatCannotBeSelectedOpensAsBuscar() = runTest {
        val viewModel = opened()
        viewModel.selectMode(EffortMode.BUSCAR_EN_DETALLE)

        open(viewModel, seedChat(mode = EffortMode.PENSAMIENTO_PROFUNDO))

        assertEquals(EffortMode.BUSCAR, viewModel.state.value.mode)
    }

    @Test
    fun continuingWithAnotherActiveVersionKeepsTheOldLabelsAndAddsAfterTheLastPosition() = runTest {
        val viewModel = viewing1909()
        router.answer = { _, version -> EffortAnswer.Buscar(words(version, listOf(firstItem))) }
        val id = seedChat()
        open(viewModel, id)

        send(viewModel, "paz")

        val blocks = viewModel.state.value.messages.filterIsInstance<ChatMessage.Block>()
        assertEquals(listOf(RVG, RV1909), blocks.map { it.versionCode })
        assertEquals(listOf(1, 3), blocks.map { it.id })
        assertEquals(listOf(0, 1, 2, 3), chats.messages.getValue(id).map { it.position })
        assertEquals(setOf(id), chats.chats)
    }

    @Test
    fun aFailedOpenKeepsTheCurrentChatAndShowsTheNoticeThatRetries() = runTest {
        val viewModel = opened()
        send(viewModel, "uno")
        val before = viewModel.state.value.messages
        val id = seedChat("otro")
        chats.failOpen = ErrorCode.STORAGE

        open(viewModel, id)

        assertEquals(before, viewModel.state.value.messages)
        assertEquals(ChatFailure.Open(id, 1), viewModel.state.value.failure)
        assertEquals(0, viewModel.state.value.openings)

        chats.failOpen = null
        viewModel.chat.retryFailure()
        advanceUntilIdle()

        assertEquals(listOf("otro"), viewModel.texts())
        assertNull(viewModel.state.value.failure)
    }

    @Test
    fun aQuestionThatRunsWhenTheOpeningFailsStillArrives() = runTest {
        val viewModel = opened()
        router.gate = CompletableDeferred()
        send(viewModel, "uno")
        chats.failOpen = ErrorCode.STORAGE

        open(viewModel, seedChat("otro"))
        router.gate?.complete(Unit)
        advanceUntilIdle()

        assertEquals(BlockBody.Cards(listOf(firstItem), false, 15), viewModel.block().body)
        assertEquals(listOf("uno"), viewModel.texts())
        assertTrue(chats.finished.contains("uno"))
    }

    @Test
    fun aQuestionThatRunsWhenTheOtherChatOpensIsCancelledAndSavesNothing() = runTest {
        val viewModel = opened()
        router.gate = CompletableDeferred()
        send(viewModel, "uno")

        open(viewModel, seedChat("otro"))
        router.gate?.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf("otro"), viewModel.texts())
        assertEquals(false, viewModel.state.value.busy)
        assertTrue(chats.started.isEmpty())
    }

    @Test
    fun leavingAChatAndReopeningItWhileItsSaveRunsShowsTheLastReply() = runTest {
        val viewModel = opened()
        send(viewModel, "uno")
        val gate = CompletableDeferred<Unit>()
        chats.gate = gate
        send(viewModel, "dos")
        viewModel.chat.newChat()

        viewModel.chat.open(1L)
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf("uno", "dos"), viewModel.texts())
    }

    @Test
    fun twoQuickOpensShowTheSecondOne() = runTest {
        val viewModel = opened()
        val first = seedChat("primero")
        val second = seedChat("segundo")
        val gate = CompletableDeferred<Unit>()
        chats.openGate = gate

        viewModel.chat.open(first)
        advanceUntilIdle()
        viewModel.chat.open(second)
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf("segundo"), viewModel.texts())
        assertEquals(1, viewModel.state.value.openings)
        send(viewModel, "tercero")
        assertEquals(listOf(0, 1, 2, 3), chats.messages.getValue(second).map { it.position })
    }

    @Test
    fun tappingTheOpenChatCancelsAnOpeningThatStillWaits() = runTest {
        val viewModel = opened()
        send(viewModel, "uno")
        val other = seedChat("otro")
        val gate = CompletableDeferred<Unit>()
        chats.gate = gate
        send(viewModel, "dos")

        viewModel.chat.open(other)
        advanceUntilIdle()
        viewModel.chat.open(1L)
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf("uno", "dos"), viewModel.texts())
        assertEquals(0, viewModel.state.value.openings)
        send(viewModel, "tres")
        assertEquals(listOf(0, 1, 2, 3, 4, 5), chats.messages.getValue(1L).map { it.position })
    }

    @Test
    fun aNewChatCancelsAnOpeningThatStillWaits() = runTest {
        val viewModel = opened()
        send(viewModel, "uno")
        val other = seedChat("otro")
        val gate = CompletableDeferred<Unit>()
        chats.gate = gate
        send(viewModel, "dos")

        viewModel.chat.open(other)
        advanceUntilIdle()
        viewModel.chat.newChat()
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(emptyList<String>(), viewModel.texts())
        assertEquals(0, viewModel.state.value.openings)
        assertEquals(listOf(0, 1, 2, 3), chats.messages.getValue(1L).map { it.position })
    }

    @Test
    fun anOpeningCancelledWhileItsReadFailsShowsNoNoticeWhenItIsReleased() = runTest {
        val viewModel = opened()
        send(viewModel, "uno")
        val gate = CompletableDeferred<Unit>()
        chats.openGate = gate
        chats.openIgnoresCancel = true
        chats.failOpen = ErrorCode.STORAGE

        viewModel.chat.open(seedChat("otro"))
        advanceUntilIdle()
        viewModel.chat.newChat()
        val fresh = viewModel.state.value
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(emptyList<String>(), viewModel.texts())
        assertEquals(fresh, viewModel.state.value)
        assertEquals(0, viewModel.state.value.openings)
        assertNull(viewModel.state.value.failure)
    }

    @Test
    fun aFailedOpenKeepsTheSaveNoticeAndReintentarStillSaves() = runTest {
        chats.failure = ErrorCode.STORAGE
        val viewModel = opened()
        send(viewModel, "uno")
        val before = viewModel.state.value.failure
        assertEquals(ChatFailure.Save(1), before)
        val other = seedChat("otro")
        chats.failOpen = ErrorCode.STORAGE

        open(viewModel, other)

        assertEquals(before, viewModel.state.value.failure)
        assertEquals(listOf("uno"), viewModel.texts())

        chats.failure = null
        chats.failOpen = null
        viewModel.chat.retryFailure()
        advanceUntilIdle()

        assertNull(viewModel.state.value.failure)
        val created = (chats.chats - other).single()
        assertEquals(listOf(0, 1), chats.messages.getValue(created).map { it.position })
    }

    @Test
    fun tappingTheOpenChatOnlySendsTheEvent() = runTest {
        val viewModel = opened()
        val seen = events(viewModel)
        val id = seedChat()
        open(viewModel, id)
        val reads = chats.opened

        open(viewModel, id)

        assertEquals(reads, chats.opened)
        assertEquals(1, viewModel.state.value.openings)
        assertEquals(2, seen.count { it is CharlarEvent.ChatOpened })
    }
}
