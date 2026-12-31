package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.domain.chats.Deletion
import io.github.gamug.evangeliza.domain.chats.OpenChatSession
import io.github.gamug.evangeliza.domain.chats.SavedChats
import io.github.gamug.evangeliza.domain.chats.SavedExchange
import io.github.gamug.evangeliza.domain.chats.SessionSave
import io.github.gamug.evangeliza.domain.search.EffortMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * The chat that is open in Charlar and its saving (WI-032). It owns the ids of the messages, which only grow, because
 * they are the positions of the saved rows; the session that saves; and one queue for saves and deletions, so an
 * exchange is saved after the one before it and a deletion is judged after the save that was running. A save belongs to
 * the session that was open when the reply arrived, so it goes to that chat even after the Reader moved on.
 * [cancelRun] stops the question that is running.
 */
internal class OpenChatModel(
    private val state: MutableStateFlow<CharlarUiState>,
    private val savedChats: SavedChats,
    private val scope: CoroutineScope,
    private val cancelRun: () -> Unit
) {
    private var ids = 0
    private var attempts = 0
    private var session = OpenChatSession(savedChats, conversationId = null)
    private var failed: OpenChatSession? = null
    private val queue = Mutex()

    init {
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            savedChats.deletions.collect { deletion -> queue.withLock { onDeletion(deletion) } }
        }
    }

    fun nextId(): Int = ids++

    /** A reply is on screen: [exchange] is saved in the background; null (a failure or a banner) saves nothing. */
    fun replied(exchange: SavedExchange?) {
        if (exchange == null) return
        val owner = session
        scope.launch(start = CoroutineStart.UNDISPATCHED) { persist(owner, exchange) }
    }

    /** Opens an empty chat: the question that runs stops and is not saved, and the field takes [draft] (answer 74). */
    fun startNew(mode: EffortMode, draft: String) {
        cancelRun()
        session = OpenChatSession(savedChats, conversationId = null)
        state.update {
            it.copy(
                mode = mode,
                draft = draft,
                messages = emptyList(),
                busy = false,
                sheet = null,
                arrivals = it.arrivals + 1
            )
        }
    }

    /** "Nuevo chat": an empty chat in Buscar, with an empty field. */
    fun newChat() = startNew(EffortMode.BUSCAR, draft = "")

    /** "Reintentar" of the notice: the messages that are missing are saved into the chat they belong to. */
    fun retryFailure() {
        val owner = failed ?: return
        scope.launch(start = CoroutineStart.UNDISPATCHED) { persist(owner, exchange = null) }
    }

    /** The notice went away without a tap: what is missing stays for the next save of its chat. */
    fun dismissFailure() {
        failed = null
        state.update { it.copy(failure = null) }
    }

    private suspend fun persist(owner: OpenChatSession, exchange: SavedExchange?) {
        withContext(NonCancellable) {
            queue.withLock {
                when (owner.save(exchange)) {
                    SessionSave.DONE -> dismissFailure()

                    SessionSave.FAILED -> {
                        failed = owner
                        state.update { it.copy(failure = ChatFailure.Save(++attempts)) }
                    }

                    SessionSave.GONE -> {
                        if (failed === owner) dismissFailure()
                        if (owner === session) newChat()
                    }
                }
            }
        }
    }

    // The queue is held: the open chat was stored, and a new chat starts when it is gone.
    private suspend fun onDeletion(deletion: Deletion) {
        val open = session.conversationId ?: return
        val gone = when (deletion) {
            is Deletion.One -> deletion.conversationId == open
            Deletion.All -> !savedChats.isStored(open)
        }
        if (gone) newChat()
    }
}
