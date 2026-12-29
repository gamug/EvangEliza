package io.github.gamug.evangeliza.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DispatcherProvider
import io.github.gamug.evangeliza.domain.provider.ProviderKeys
import io.github.gamug.evangeliza.domain.provider.ProviderPreset
import io.github.gamug.evangeliza.domain.provider.ProviderSelection
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * S-21: the provider list and the key of the chosen provider. Storage and key calls run off the
 * main thread and one at a time ([AiSettingsWork]). The typed key lives only here: it is not in
 * saved state, a log or the text of any state. [keyRejected] shows the banner of the provider that
 * refused the key.
 */
class AiSettingsViewModel(
    selection: ProviderSelection,
    keys: ProviderKeys,
    dispatchers: DispatcherProvider,
    logger: AppLogger,
    keyRejected: Boolean = false
) : ViewModel() {
    private val work = AiSettingsWork(selection, keys, dispatchers, logger)
    private val _state = MutableStateFlow<AiSettingsState>(AiSettingsState.Loading)
    val state: StateFlow<AiSettingsState> = _state.asStateFlow()

    private val notices = Channel<AiSettingsEvent>(Channel.BUFFERED)

    /** The notices to show: a provider chosen, a key saved, an action that failed. */
    val events: Flow<AiSettingsEvent> = notices.receiveAsFlow()

    private val serial = Mutex()
    private var failure: AiSettingsFailure? = null

    init {
        viewModelScope.launch {
            serial.withLock { _state.value = work.load(keyRejected) }
        }
    }

    /** Saves [preset] as the provider; with none marked, a tap tries again. */
    fun choose(preset: ProviderPreset) = run { work.choose(it, preset) }

    fun onKeyChange(text: String) = edit {
        if (it.controlsEnabled) it.copy(typedKey = TypedKey(text)) else it
    }

    fun toggleReveal() = edit { it.copy(revealed = !it.revealed) }

    fun save() = run { work.save(it) }

    fun askRemove() = edit { if (it.canRemove) it.copy(confirmingRemove = true) else it }

    fun dismissRemove() = edit { it.copy(confirmingRemove = false) }

    fun confirmRemove() {
        edit { it.copy(confirmingRemove = false) }
        run { work.remove(it) }
    }

    /** Repeats the last action that failed. */
    fun retry() {
        when (val action = failure) {
            is AiSettingsFailure.Choose -> choose(action.preset)
            AiSettingsFailure.SaveKey -> save()
            AiSettingsFailure.RemoveKey -> run { work.remove(it) }
            null -> Unit
        }
    }

    // Actions run one at a time, in the order they were asked.
    private fun run(action: suspend (AiSettingsState.Ready) -> AiSettingsOutcome) {
        viewModelScope.launch {
            serial.withLock {
                val ready = _state.value as? AiSettingsState.Ready
                val outcome = ready?.let { action(it) } ?: return@withLock
                edit(outcome.change)
                // A later success ends the failure that Reintentar would repeat.
                if (outcome !== AiSettingsOutcome.None) failure = outcome.failure
                outcome.event?.let { notices.trySend(it) }
            }
        }
    }

    private fun edit(change: (AiSettingsState.Ready) -> AiSettingsState.Ready) {
        _state.value = (_state.value as? AiSettingsState.Ready)?.let(change) ?: return
    }
}
