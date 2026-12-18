package io.github.gamug.evangeliza.ui.annotations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.annotations.AnnotationListItem
import io.github.gamug.evangeliza.domain.annotations.GetAnnotationList
import io.github.gamug.evangeliza.domain.reading.ResolveReadingVersion
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** What the bookmarks and notes panel of the drawer shows. */
sealed interface AnnotationsUiState {
    data object Loading : AnnotationsUiState

    data object Empty : AnnotationsUiState

    data class Loaded(val versionName: String, val items: List<AnnotationListItem>) :
        AnnotationsUiState

    data object Error : AnnotationsUiState
}

/** S-07: the bookmarks and notes for the version being read; [refresh] loads them again. */
class AnnotationsViewModel(
    private val resolveVersion: ResolveReadingVersion,
    private val getList: GetAnnotationList
) : ViewModel() {
    private val _state = MutableStateFlow<AnnotationsUiState>(AnnotationsUiState.Loading)
    val state: StateFlow<AnnotationsUiState> = _state.asStateFlow()

    private var job: Job? = null

    /** Reads the list again, as when the drawer opens. Content on screen stays until the answer. */
    fun refresh() {
        job?.cancel()
        if (_state.value is AnnotationsUiState.Error) _state.value = AnnotationsUiState.Loading
        job = viewModelScope.launch {
            _state.value = try {
                val version = resolveVersion()
                val items = getList(version)
                if (items.isEmpty()) {
                    AnnotationsUiState.Empty
                } else {
                    AnnotationsUiState.Loaded(version.name, items)
                }
            } catch (_: DomainException) {
                AnnotationsUiState.Error
            }
        }
    }
}
