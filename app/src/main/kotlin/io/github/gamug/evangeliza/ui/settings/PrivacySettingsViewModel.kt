package io.github.gamug.evangeliza.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.chats.ChangeOutcome
import io.github.gamug.evangeliza.domain.chats.ChatRepository
import io.github.gamug.evangeliza.domain.chats.HistorySetting
import io.github.gamug.evangeliza.domain.chats.HistoryState
import io.github.gamug.evangeliza.domain.chats.SavedChats
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What the page knows about the saved chats: no count before the read ends or after it failed. */
sealed interface PrivacyChats {
    data object Reading : PrivacyChats

    data object Failed : PrivacyChats

    data class Counted(val count: Int) : PrivacyChats
}

/**
 * What S-22 shows. [saving] is the switch "Guardar historial": on until the value was read, and off when it cannot be
 * read. [asking] is the dialog of Borrar todo and [deleting] is true while the deletion runs.
 */
data class PrivacyState(
    val saving: Boolean = true,
    val chats: PrivacyChats = PrivacyChats.Reading,
    val asking: Boolean = false,
    val deleting: Boolean = false
) {
    /** Borrar todo works only with a count of at least one chat, and not while a deletion runs. */
    val canDelete: Boolean
        get() = !deleting && (chats as? PrivacyChats.Counted)?.let { it.count > 0 } == true
}

/** One notice of S-22. */
sealed interface PrivacyEvent {
    /** Every chat was deleted: "Se borraron todos los chats". */
    data object Deleted : PrivacyEvent

    /** The deletion failed and every chat is kept: "No se pudo borrar" with Reintentar. */
    data object DeleteFailed : PrivacyEvent

    /** The switch could not be stored and keeps its value: "No se pudo guardar" with Reintentar. */
    data object SaveFailed : PrivacyEvent
}

/** What Reintentar of the notice on screen repeats. */
private sealed interface PrivacyRetry {
    data object Delete : PrivacyRetry

    data class Save(val on: Boolean) : PrivacyRetry
}

/**
 * S-22: the switch "Guardar historial" (the one of the drawer), the count of the saved chats and Borrar todo.
 * [follow] runs while the screen shows: it reads the count again after each stored write. The deletion goes through
 * [SavedChats], so the chat that is open in Charlar hears of it and starts a new one.
 */
class PrivacySettingsViewModel(
    private val chats: ChatRepository,
    private val saved: SavedChats,
    private val history: HistorySetting
) : ViewModel() {
    private val _state = MutableStateFlow(PrivacyState())
    val state: StateFlow<PrivacyState> = _state.asStateFlow()

    private val notices = Channel<PrivacyEvent>(Channel.BUFFERED)

    /** The notices to show: the end of a deletion, and a deletion or a switch that failed. */
    val events: Flow<PrivacyEvent> = notices.receiveAsFlow()

    private var read: Job? = null
    private var retry: PrivacyRetry? = null

    /** Follows the switch and the stored writes until the caller is cancelled, which is when the screen goes. */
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

    /** A tap on the switch: [on] is stored first; a failure keeps the value and shows the notice. */
    fun setSaving(on: Boolean) {
        viewModelScope.launch {
            if (history.change(on)) {
                _state.update { it.copy(saving = on) }
                retry = retry.takeUnless { it is PrivacyRetry.Save }
            } else {
                retry = PrivacyRetry.Save(on)
                notices.trySend(PrivacyEvent.SaveFailed)
            }
        }
    }

    /** Borrar todo: the dialog asks, unless there is nothing to delete or a deletion runs. */
    fun ask() = _state.update { if (it.canDelete) it.copy(asking = true) else it }

    /** Cancelar, Back or a tap outside the dialog; it does nothing while the deletion runs. */
    fun cancel() = _state.update { if (it.deleting) it else it.copy(asking = false) }

    /** Borrar todo in the dialog. */
    fun confirm() {
        if (_state.value.asking) deleteAll()
    }

    /** Reintentar of the notice: the same change again, without asking. */
    fun retry() {
        when (val again = retry) {
            PrivacyRetry.Delete -> deleteAll()
            is PrivacyRetry.Save -> setSaving(again.on)
            null -> Unit
        }
    }

    private fun deleteAll() {
        var started = false
        _state.update {
            started = !it.deleting
            if (started) it.copy(deleting = true) else it
        }
        if (!started) return
        viewModelScope.launch {
            val failed = saved.deleteAll() is ChangeOutcome.Failed
            _state.update { it.copy(asking = false, deleting = false) }
            retry = if (failed) {
                PrivacyRetry.Delete
            } else {
                retry.takeUnless { it is PrivacyRetry.Delete }
            }
            notices.trySend(if (failed) PrivacyEvent.DeleteFailed else PrivacyEvent.Deleted)
            if (!failed) refresh()
        }
    }

    private fun refresh() {
        read?.cancel()
        read = viewModelScope.launch {
            val found = try {
                PrivacyChats.Counted(chats.count())
            } catch (_: DomainException) {
                PrivacyChats.Failed
            }
            _state.update { it.copy(chats = found) }
        }
    }
}
