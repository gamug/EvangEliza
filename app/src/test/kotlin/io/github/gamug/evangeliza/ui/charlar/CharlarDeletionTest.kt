package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.search.EffortMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** The notice of a chat that is deleted goes with the chat (WI-032, answer 93); any other notice stays. */
@OptIn(ExperimentalCoroutinesApi::class)
class CharlarDeletionTest : CharlarViewModelFixture() {
    private fun CharlarViewModel.failure() = state.value.failure

    /** A chat that cannot be opened: its notice shows and the current chat stays. */
    private fun TestScope.unopenable(): Pair<CharlarViewModel, Long> {
        val viewModel = viewModel()
        val id = chats.seed("otro", EffortMode.BUSCAR, emptyList())
        chats.failOpen = ErrorCode.STORAGE
        viewModel.chat.open(id)
        advanceUntilIdle()
        chats.failOpen = null
        return viewModel to id
    }

    /** A chat that is saved (id 1) whose next reply cannot be saved: the notice of the save shows. */
    private fun TestScope.unsaved(): CharlarViewModel {
        val viewModel = viewModel()
        send(viewModel, "luz")
        chats.failure = ErrorCode.STORAGE
        send(viewModel, "otra")
        chats.failure = null
        return viewModel
    }

    @Test
    fun theNoticeOfAChatThatDidNotOpenGoesWhenThatChatIsDeleted() = runTest {
        val (viewModel, id) = unopenable()
        assertEquals(ChatFailure.Open(id, 1), viewModel.failure())

        savedChats.delete(id)
        advanceUntilIdle()

        assertNull(viewModel.failure())
    }

    @Test
    fun theNoticeOfAChatThatDidNotOpenStaysWhenAnotherChatIsDeleted() = runTest {
        val (viewModel, id) = unopenable()
        val other = chats.seed("tercero", EffortMode.BUSCAR, emptyList())

        savedChats.delete(other)
        advanceUntilIdle()

        assertEquals(ChatFailure.Open(id, 1), viewModel.failure())
    }

    @Test
    fun deletingAllChatsRemovesTheNoticeOfAChatThatDidNotOpen() = runTest {
        val (viewModel, _) = unopenable()

        savedChats.deleteAll()
        advanceUntilIdle()

        assertNull(viewModel.failure())
    }

    @Test
    fun theNoticeOfASaveGoesWhenThatChatIsDeletedAndRetryThenSavesNothing() = runTest {
        val viewModel = unsaved()
        assertNotNull(viewModel.failure())

        savedChats.delete(1L)
        advanceUntilIdle()

        assertNull(viewModel.failure())
        viewModel.chat.retryFailure()
        advanceUntilIdle()
        assertNull(viewModel.failure())
        assertEquals(emptySet<Long>(), chats.chats)
    }

    @Test
    fun deletingAllChatsRemovesTheNoticeOfASaveIntoAChatThatIsGone() = runTest {
        val viewModel = unsaved()

        savedChats.deleteAll()
        advanceUntilIdle()

        assertNull(viewModel.failure())
    }

    @Test
    fun theNoticeOfASaveStaysWhenAnotherChatIsDeleted() = runTest {
        val viewModel = unsaved()
        val other = chats.seed("tercero", EffortMode.BUSCAR, emptyList())
        val notice = viewModel.failure()

        savedChats.delete(other)
        advanceUntilIdle()

        assertEquals(notice, viewModel.failure())
    }

    @Test
    fun theNoticeOfAChatThatWasNeverSavedStaysWhenAChatIsDeleted() = runTest {
        chats.failure = ErrorCode.STORAGE
        val viewModel = viewModel()
        send(viewModel, "luz")
        chats.failure = null
        val other = chats.seed("tercero", EffortMode.BUSCAR, emptyList())
        val notice = viewModel.failure()
        assertNotNull(notice)

        savedChats.delete(other)
        advanceUntilIdle()

        assertEquals(notice, viewModel.failure())
    }
}
