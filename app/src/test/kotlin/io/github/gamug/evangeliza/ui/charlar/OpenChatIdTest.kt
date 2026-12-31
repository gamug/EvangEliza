package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.domain.chats.ChatContent
import io.github.gamug.evangeliza.domain.chats.ChatMessage as SavedMessage
import io.github.gamug.evangeliza.domain.chats.MessageRole
import io.github.gamug.evangeliza.domain.search.EffortMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The state of Charlar knows which saved chat is open, so the drawer can mark its row (WI-032). */
@OptIn(ExperimentalCoroutinesApi::class)
class OpenChatIdTest : CharlarViewModelFixture() {
    @Test
    fun aNewChatHasNoId() = runTest {
        assertNull(viewModel().state.value.conversationId)
    }

    @Test
    fun theFirstSaveGivesTheChatItsId() = runTest {
        val viewModel = viewModel()

        send(viewModel, "luz")

        assertEquals(1L, viewModel.state.value.conversationId)
    }

    @Test
    fun withTheSwitchOffNothingIsSavedAndTheChatHasNoId() = runTest {
        saveSwitch.change(on = false)
        val viewModel = viewModel()

        send(viewModel, "luz")

        assertNull(viewModel.state.value.conversationId)
    }

    @Test
    fun openingAChatSetsItsIdAndANewChatClearsIt() = runTest {
        val id = chats.seed(
            "luz",
            EffortMode.BUSCAR,
            listOf(
                SavedMessage(0, MessageRole.USER, "luz"),
                SavedMessage(1, MessageRole.RESULTS, ChatContent.WORDS, RVG)
            )
        )
        val viewModel = viewModel()

        viewModel.chat.open(id)
        advanceUntilIdle()
        assertEquals(id, viewModel.state.value.conversationId)

        viewModel.chat.newChat()
        assertNull(viewModel.state.value.conversationId)
    }

    @Test
    fun aLateSaveOfTheOldChatDoesNotMarkTheNewOne() = runTest {
        val viewModel = viewModel()
        val gate = CompletableDeferred<Unit>()
        chats.gate = gate
        send(viewModel, "luz")

        viewModel.chat.newChat()
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(setOf(1L), chats.chats)
        assertNull(viewModel.state.value.conversationId)
    }
}
