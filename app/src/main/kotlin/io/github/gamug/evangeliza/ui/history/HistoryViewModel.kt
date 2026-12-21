package io.github.gamug.evangeliza.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.reading.GetReadingHistory
import io.github.gamug.evangeliza.domain.reading.ResolveReadingVersion
import java.time.ZoneId
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** What the history panel of the drawer shows. */
sealed interface HistoryUiState {
    data object Loading : HistoryUiState

    data object Empty : HistoryUiState

    data class Loaded(
        val versionName: String,
        val sections: List<HistorySection>,
        val zone: ZoneId
    ) : HistoryUiState

    data object Error : HistoryUiState
}

/** S-06: the reading history for the version being read; [refresh] loads it again. */
class HistoryViewModel(
    private val resolveVersion: ResolveReadingVersion,
    private val getHistory: GetReadingHistory,
    private val clock: () -> Long = System::currentTimeMillis,
    private val zone: () -> ZoneId = ZoneId::systemDefault
) : ViewModel() {
    private val _state = MutableStateFlow<HistoryUiState>(HistoryUiState.Loading)
    val state: StateFlow<HistoryUiState> = _state.asStateFlow()

    private var job: Job? = null

    /** Reads the history again, as when the drawer opens. Content on screen stays until the answer. */
    fun refresh() {
        job?.cancel()
        if (_state.value is HistoryUiState.Error) _state.value = HistoryUiState.Loading
        job = viewModelScope.launch {
            _state.value = try {
                val version = resolveVersion()
                val entries = getHistory(version)
                val here = zone()
                if (entries.isEmpty()) {
                    HistoryUiState.Empty
                } else {
                    HistoryUiState.Loaded(version.name, groupHistory(entries, clock(), here), here)
                }
            } catch (_: DomainException) {
                HistoryUiState.Error
            }
        }
    }
}
