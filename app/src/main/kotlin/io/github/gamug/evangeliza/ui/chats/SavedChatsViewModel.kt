package io.github.gamug.evangeliza.ui.chats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.chats.ChatRepository
import io.github.gamug.evangeliza.domain.chats.HistorySetting
import io.github.gamug.evangeliza.domain.chats.HistoryState
import io.github.gamug.evangeliza.domain.chats.SavedChats
import io.github.gamug.evangeliza.domain.chats.SavedConversation
import io.github.gamug.evangeliza.ui.history.DaySection
import io.github.gamug.evangeliza.ui.history.groupByDay
import java.time.ZoneId
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val SKELETON_DELAY = 300.milliseconds

private fun isSwitch(failure: DrawerFailure?) = failure is SwitchFailure

/** The day groups of the saved chats, newest first. */
typealias ChatSection = DaySection<SavedConversation>

/** What the list of the drawer shows. [Waiting] draws nothing; the placeholders come after the skeleton delay. */
sealed interface SavedChatsList {
    data object Waiting : SavedChatsList

    data object Loading : SavedChatsList

    data object Empty : SavedChatsList

    data class Loaded(val sections: List<ChatSection>, val zone: ZoneId) : SavedChatsList

    data object Error : SavedChatsList
}

/** The notice of the drawer that comes from what the Reader did; the newest replaces the one before (row 91). */
sealed interface DrawerFailure

/** The switch could not be stored; [attempt] grows with each failure, so a repeat shows again (answer 83). */
data class SwitchFailure(val target: Boolean, val attempt: Int) : DrawerFailure

/**
 * [saving] is the switch "Guardar historial": on until the value was read, and off when it cannot be read. [asking]
 * is the deletion that the dialog asks about, [deleting] is true while it runs and [announcement] is what a screen
 * reader says when a deletion ended and [opener] is what opened the dialog or the field, so the focus can return to
 * it (see [ChatDeletion]). [renaming] is the name being changed and [focusTick] grows when the field ends, so the
 * focus returns to the button of the chat; they live here so a turn of the screen keeps them.
 */
data class SavedChatsUiState(
    val list: SavedChatsList = SavedChatsList.Waiting,
    val saving: Boolean = true,
    val failure: DrawerFailure? = null,
    val asking: DeleteTarget? = null,
    val deleting: Boolean = false,
    val announcement: DeleteAnnouncement? = null,
    val opener: DeleteTarget? = null,
    val renaming: RenameSession? = null,
    val focusTick: Int = 0
)

/**
 * S-16: the list of saved chats and the switch of the drawer. [follow] runs while the drawer is open: it reads the list
 * again after each stored write. The switch moves only when the new value is stored.
 */
class SavedChatsViewModel(
    private val chats: ChatRepository,
    private val saved: SavedChats,
    private val history: HistorySetting,
    private val clock: () -> Long = System::currentTimeMillis,
    private val zone: () -> ZoneId = ZoneId::systemDefault,
    private val skeletonDelay: Duration = SKELETON_DELAY
) : ViewModel() {
    private val _state = MutableStateFlow(SavedChatsUiState())
    val state: StateFlow<SavedChatsUiState> = _state.asStateFlow()

    /** Deleting one chat or all of them; the panel and the dialog call it. */
    internal val deletion = ChatDeletion(_state, saved, viewModelScope, ::refresh)

    /** Changing the name of a chat; the row, its field and the notice call it. */
    internal val renaming = ChatRenaming(_state, saved, viewModelScope, ::refresh)

    private var read: Job? = null
    private var attempts = 0

    /** Follows the switch and the stored writes until the caller is cancelled, which is when the drawer closes. */
    suspend fun follow() {
        coroutineScope {
            history.current()
            launch {
                history.state.collect { value ->
                    _state.update { it.copy(saving = value == HistoryState.ON) }
                }
            }
            saved.changes.collect { refresh() }
        }
    }

    /** Reads the list again; rows on screen stay until the answer, and an error goes back to waiting. */
    fun refresh() {
        read?.cancel()
        if (_state.value.list is SavedChatsList.Error) show(SavedChatsList.Waiting)
        read = viewModelScope.launch {
            val placeholders = launch {
                delay(skeletonDelay)
                if (_state.value.list is SavedChatsList.Waiting) show(SavedChatsList.Loading)
            }
            val list = try {
                toList(chats.list())
            } catch (_: DomainException) {
                SavedChatsList.Error
            }
            placeholders.cancel()
            show(list)
        }
    }

    /** A tap on the switch: [on] is stored first; a failure keeps the value and shows the notice. */
    fun setSaving(on: Boolean) {
        viewModelScope.launch {
            val stored = history.change(on)
            _state.update {
                if (stored) {
                    it.copy(saving = on, failure = it.failure.takeUnless(::isSwitch))
                } else {
                    it.copy(failure = SwitchFailure(on, ++attempts))
                }
            }
        }
    }

    /** "Reintentar" of the notice: the same change again. */
    fun retrySaving() {
        (_state.value.failure as? SwitchFailure)?.let { setSaving(it.target) }
    }

    /** "Reintentar" of whichever notice shows: the switch, the deletion, or the rename (it saves the field). */
    fun retry() {
        when (_state.value.failure) {
            is SwitchFailure -> retrySaving()
            is DeleteFailure -> deletion.retry()
            is RenameFailure -> renaming.save()
            null -> Unit
        }
    }

    fun dismissFailure() = _state.update { it.copy(failure = null) }

    private fun show(list: SavedChatsList) = _state.update { it.copy(list = list) }

    private fun toList(found: List<SavedConversation>): SavedChatsList {
        if (found.isEmpty()) return SavedChatsList.Empty
        val here = zone()
        return SavedChatsList.Loaded(groupByDay(found, clock(), here) { it.updatedAt }, here)
    }
}
