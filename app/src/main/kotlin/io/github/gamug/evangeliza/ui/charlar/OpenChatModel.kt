package io.github.gamug.evangeliza.ui.charlar

import io.github.gamug.evangeliza.domain.chats.ChatStore
import io.github.gamug.evangeliza.domain.chats.Deletion
import io.github.gamug.evangeliza.domain.chats.OpenChatSession
import io.github.gamug.evangeliza.domain.chats.OpenOutcome
import io.github.gamug.evangeliza.domain.chats.RestoredChat
import io.github.gamug.evangeliza.domain.chats.SavedExchange
import io.github.gamug.evangeliza.domain.chats.SessionSave
import io.github.gamug.evangeliza.domain.search.EffortMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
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
 * [cancelRun] stops the question that is running and [send] tells the screen that a chat opened.
 */
internal class OpenChatModel(
    private val state: MutableStateFlow<CharlarUiState>,
    private val store: ChatStore,
    private val scope: CoroutineScope,
    private val cancelRun: () -> Unit,
    private val send: (CharlarEvent) -> Unit
) {
    private val savedChats = store.saved
    private var opening: Job? = null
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
        opening?.cancel()
        cancelRun()
        session = OpenChatSession(savedChats, conversationId = null)
        state.update {
            it.copy(
                mode = mode,
                draft = draft,
                messages = emptyList(),
                busy = false,
                sheet = null,
                arrivals = it.arrivals + 1,
                conversationId = null
            )
        }
    }

    /** "Nuevo chat": an empty chat in Buscar, with an empty field. */
    fun newChat() = startNew(EffortMode.BUSCAR, draft = "")

    /**
     * Opens the saved chat [id] (answers 75 and 76): it waits for the saves and deletions in the queue, and only when
     * the chat is read do the running question stop and the chat replace the open one, with the field empty and the
     * mode restored. A chat that cannot be opened leaves everything as it is and shows the notice. A newer opening
     * replaces one that still waits. The chat that is open only sends the event.
     */
    fun open(id: Long) {
        opening?.cancel()
        if (id == session.conversationId) {
            send(CharlarEvent.ChatOpened)
            return
        }
        opening = scope.launch {
            queue.withLock {
                val outcome = store.opener(id)
                ensureActive()
                if (outcome is OpenOutcome.Opened) {
                    cancelRun()
                    session = OpenChatSession(savedChats, outcome.chat.conversationId)
                    ids = maxOf(ids, outcome.chat.lastPosition + 1)
                    state.update { it.opened(outcome.chat) }
                    send(CharlarEvent.ChatOpened)
                } else if (state.value.failure !is ChatFailure.Save) {
                    // A notice of a save stays (answer 77); the code of this failure is only logged by the opener.
                    state.update { it.copy(failure = ChatFailure.Open(id, ++attempts)) }
                }
            }
        }
    }

    /**
     * "Reintentar" of the notice: a chat that did not open is opened again; the messages that are missing are saved
     * into the chat they belong to.
     */
    fun retryFailure() {
        (state.value.failure as? ChatFailure.Open)?.let { return open(it.conversationId) }
        val owner = failed ?: return
        scope.launch(start = CoroutineStart.UNDISPATCHED) { persist(owner, exchange = null) }
    }

    /** The notice went away without a tap: what is missing stays for the next save of its chat. */
    fun dismissFailure() {
        failed = null
        state.update { it.copy(failure = null) }
    }

    // A notice of a chat that did not open stays: only a notice of a save goes when a save works.
    private fun clearSaveFailure() {
        failed = null
        state.update { if (it.failure is ChatFailure.Save) it.copy(failure = null) else it }
    }

    private suspend fun persist(owner: OpenChatSession, exchange: SavedExchange?) {
        withContext(NonCancellable) {
            queue.withLock {
                when (owner.save(exchange)) {
                    SessionSave.DONE -> {
                        clearSaveFailure()
                        // A late save of a chat that was left must not mark the one that is open now.
                        if (owner === session) {
                            state.update { it.copy(conversationId = owner.conversationId) }
                        }
                    }

                    SessionSave.FAILED -> {
                        failed = owner
                        state.update { it.copy(failure = ChatFailure.Save(++attempts)) }
                    }

                    SessionSave.GONE -> {
                        if (failed === owner) clearSaveFailure()
                        if (owner === session) newChat()
                    }
                }
            }
        }
    }

    // The queue is held. The notice of a deleted chat goes with it (answer 93); then the open chat was stored, and a
    // new chat starts when it is gone.
    private suspend fun onDeletion(deletion: Deletion) {
        val shown = state.value.failure
        val owner = failed?.conversationId
        val noticeGone = when {
            shown is ChatFailure.Open && deletion is Deletion.One ->
                shown.conversationId == deletion.conversationId

            shown is ChatFailure.Save && deletion is Deletion.One ->
                owner == deletion.conversationId

            shown is ChatFailure.Open -> true

            shown is ChatFailure.Save -> owner != null && !savedChats.isStored(owner)

            else -> false
        }
        if (noticeGone) dismissFailure()
        val open = session.conversationId ?: return
        val gone = when (deletion) {
            is Deletion.One -> deletion.conversationId == open
            Deletion.All -> !savedChats.isStored(open)
        }
        if (gone) newChat()
    }
}

/** The chat as the Reader sees it once [chat] is open: its messages, its mode, an empty field and no sheet. */
private fun CharlarUiState.opened(chat: RestoredChat) = copy(
    mode = chat.mode,
    draft = "",
    messages = chat.toMessages(),
    busy = false,
    sheet = null,
    arrivals = arrivals + 1,
    openings = openings + 1,
    conversationId = chat.conversationId,
    failure = failure.takeUnless { it is ChatFailure.Open }
)
