package io.github.gamug.evangeliza.ui.chats

import androidx.compose.foundation.text.input.TextFieldState
import io.github.gamug.evangeliza.domain.charlar.QuestionText
import io.github.gamug.evangeliza.domain.chats.ChangeOutcome
import io.github.gamug.evangeliza.domain.chats.SavedChats
import io.github.gamug.evangeliza.domain.chats.SavedConversation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The chat [id] whose name is being changed. [field] holds the text, so scrolling or a new read of the list does not
 * lose it, and it lives in the view model, so a turn of the screen keeps it. [saving] is true while the write runs.
 */
data class RenameSession(
    val id: Long,
    val original: String,
    val field: TextFieldState,
    val saving: Boolean = false
)

/** The name could not be stored; [attempt] grows with each failure, so a repeat shows again (answer 94). */
data class RenameFailure(val attempt: Int) : DrawerFailure

/** True when Guardar nombre is on: the field is not being saved and holds a name (answer 95). */
internal fun RenameSession?.canSave(): Boolean =
    this != null && !saving && QuestionText.oneLine(field.text.toString()).isNotEmpty()

/**
 * Renaming a chat from the drawer (answers 94 to 99), over the state of [SavedChatsViewModel]. One chat is renamed at
 * a time. The name goes through [QuestionText.oneLine]; the same name closes the field with no write. A failure keeps
 * the field and the text; a chat that is already gone closes the field and reads the list, with no notice. Leaving
 * the drawer discards the text; a write that runs ends by itself and shows no notice of a closed drawer.
 */
internal class ChatRenaming(
    private val state: MutableStateFlow<SavedChatsUiState>,
    private val saved: SavedChats,
    private val scope: CoroutineScope,
    private val refresh: () -> Unit
) {
    private var serial = 0
    private var closed = false

    /** "Cambiar nombre": the row becomes the field with [chat]'s name, unless a name is being saved. */
    fun start(chat: SavedConversation) = state.update {
        if (it.renaming?.saving == true) {
            it
        } else {
            closed = false
            it.copy(
                renaming = RenameSession(chat.id, chat.title, TextFieldState(chat.title)),
                opener = DeleteTarget.One(chat.id, chat.title),
                failure = it.failure.takeUnless(::isRename)
            )
        }
    }

    /** Guardar nombre, or Listo on the keyboard. */
    fun save() {
        val session = state.value.renaming?.takeIf { it.canSave() } ?: return
        val name = QuestionText.oneLine(session.field.text.toString())
        if (name == session.original) return cancel()
        state.update { it.copy(renaming = session.copy(saving = true)) }
        scope.launch {
            val outcome = saved.rename(session.id, name)
            val number = ++serial
            state.update { it.finished(session, outcome, number, open = !closed) }
            if (outcome !is ChangeOutcome.Failed) refresh()
        }
    }

    /** Cancelar, or Back: the text is discarded and the focus returns to the button of the chat. Not while saving. */
    fun cancel() = state.update {
        if (it.renaming == null || it.renaming.saving) {
            it
        } else {
            it.copy(
                renaming = null,
                failure = it.failure.takeUnless(::isRename),
                focusTick = it.focusTick + 1
            )
        }
    }

    /** The drawer closed or another chat opened: the text is discarded without asking (answer 96). */
    fun leave() {
        closed = true
        state.update { it.copy(renaming = null, opener = null) }
    }
}

private fun isRename(failure: DrawerFailure?) = failure is RenameFailure

private fun SavedChatsUiState.finished(
    session: RenameSession,
    outcome: ChangeOutcome,
    number: Int,
    open: Boolean
): SavedChatsUiState {
    // The session, not the chat: an old outcome cannot touch a new session of the same chat.
    val mine = renaming?.takeIf { it.field === session.field }
    val others = failure.takeUnless(::isRename)
    return when {
        mine == null -> copy(failure = others)

        outcome is ChangeOutcome.Failed ->
            copy(
                renaming = mine.copy(saving = false),
                failure = if (open) RenameFailure(number) else others
            )

        else -> copy(renaming = null, failure = others, focusTick = focusTick + 1)
    }
}
