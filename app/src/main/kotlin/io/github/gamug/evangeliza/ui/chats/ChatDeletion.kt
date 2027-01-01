package io.github.gamug.evangeliza.ui.chats

import io.github.gamug.evangeliza.domain.chats.ChangeOutcome
import io.github.gamug.evangeliza.domain.chats.SavedChats
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val NAME_LIMIT = 80

/** What the Reader asked to delete: one chat, with the name that the dialog shows, or every chat. */
sealed interface DeleteTarget {
    data class One(val id: Long, val title: String) : DeleteTarget

    data object All : DeleteTarget
}

/** The deletion of [target] failed; [attempt] grows with each failure, so a repeat shows again. */
data class DeleteFailure(val target: DeleteTarget, val attempt: Int) : DrawerFailure

/** A deletion ended: a screen reader says it ([all]: every chat). [serial] grows, so a repeat is said again. */
data class DeleteAnnouncement(val all: Boolean, val serial: Int)

/**
 * The deletion of chats from the drawer (answers 86 to 93), over the state of [SavedChatsViewModel]. The dialog
 * stays open with its buttons off while the deletion runs. A deleted chat and a chat that was already gone end the
 * same way: the dialog closes, [refresh] reads the list again and the end is announced. A failure closes the dialog
 * and keeps every row. A deletion that runs is not cancelled when the drawer closes.
 */
internal class ChatDeletion(
    private val state: MutableStateFlow<SavedChatsUiState>,
    private val saved: SavedChats,
    private val scope: CoroutineScope,
    private val refresh: () -> Unit
) {
    private var serial = 0
    private var closed = false

    /** The Reader chose Borrar in the menu or Borrar todo: the dialog asks, unless a deletion runs. */
    fun ask(target: DeleteTarget) = state.update {
        if (it.deleting) {
            it
        } else {
            // A new session of the drawer: only an ask that is taken starts it.
            closed = false
            it.copy(asking = target, opener = target, announcement = null)
        }
    }

    /** Cancelar, Back or a tap outside the dialog; it does nothing while the deletion runs. */
    fun cancel() = state.update { if (it.deleting) it else it.copy(asking = null) }

    /** Borrar in the dialog. */
    fun confirm() {
        state.value.asking?.let(::run)
    }

    /** Reintentar of the notice: the same deletion again, without asking. */
    fun retry() {
        (state.value.failure as? DeleteFailure)?.let { run(it.target) }
    }

    /**
     * The drawer closed: no dialog, opener or announcement stay behind. A deletion that runs ends by itself, without
     * an announcement, so one never outlives the session of the drawer that it belongs to.
     */
    fun leave() {
        closed = true
        state.update {
            val busy = it.deleting
            it.copy(asking = if (busy) it.asking else null, opener = null, announcement = null)
        }
    }

    private fun run(target: DeleteTarget) {
        var started = false
        state.update {
            started = !it.deleting
            if (started) it.copy(deleting = true) else it
        }
        if (!started) return
        scope.launch {
            val outcome = when (target) {
                is DeleteTarget.One -> saved.delete(target.id)
                DeleteTarget.All -> saved.deleteAll()
            }
            val number = ++serial
            state.update { it.finished(target, outcome, number, open = !closed) }
            // A chat that was already gone does not grow SavedChats.changes, so the list is read here.
            if (outcome !is ChangeOutcome.Failed) refresh()
        }
    }
}

private fun SavedChatsUiState.finished(
    target: DeleteTarget,
    outcome: ChangeOutcome,
    number: Int,
    open: Boolean
): SavedChatsUiState = when (outcome) {
    // A failure that comes after the drawer closed shows no notice: notices go when the drawer closes (row 80).
    is ChangeOutcome.Failed -> copy(
        asking = null,
        deleting = false,
        failure = if (open) {
            DeleteFailure(target, number)
        } else {
            failure.takeUnless { it is DeleteFailure }
        }
    )

    else -> copy(
        asking = null,
        deleting = false,
        failure = failure.takeUnless { it is DeleteFailure },
        // A chat that is gone cannot be renamed, and no button of it is left to take the focus back.
        renaming = renaming?.takeUnless { target.covers(it.id) },
        opener = opener.takeUnless { target == DeleteTarget.All || it.isCoveredBy(target) },
        announcement = DeleteAnnouncement(all = target == DeleteTarget.All, serial = number)
            .takeIf { open }
    )
}

private fun DeleteTarget.covers(id: Long) =
    this == DeleteTarget.All || (this is DeleteTarget.One && this.id == id)

private fun DeleteTarget?.isCoveredBy(target: DeleteTarget) =
    this is DeleteTarget.One && target.covers(id)

/** The number of chats that the list shows; the dialog of Borrar todo says it (answer 88). */
internal fun SavedChatsList.chatCount(): Int =
    (this as? SavedChatsList.Loaded)?.sections?.sumOf { it.entries.size } ?: 0

/** The name for the dialog: about 80 characters, then an ellipsis (answer 87); a pair of surrogates stays whole. */
internal fun String.cutForDialog(): String {
    if (length <= NAME_LIMIT) return this
    val cut = take(NAME_LIMIT)
    return (if (cut.last().isHighSurrogate()) cut.dropLast(1) else cut) + "…"
}
