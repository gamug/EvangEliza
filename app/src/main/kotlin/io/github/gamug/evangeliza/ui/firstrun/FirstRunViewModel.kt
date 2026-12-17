package io.github.gamug.evangeliza.ui.firstrun

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.bible.BibleImport
import io.github.gamug.evangeliza.domain.bible.FirstRunState
import io.github.gamug.evangeliza.domain.bible.ImportProgress
import io.github.gamug.evangeliza.domain.settings.TabsCardNotice
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Starts the first-launch import and turns its state into what the screen shows. */
class FirstRunViewModel(
    private val bibleImport: BibleImport,
    private val tabsCard: TabsCardNotice
) : ViewModel() {
    val uiState: StateFlow<FirstRunUiState> = bibleImport.state
        .map(::uiStateOf)
        .stateIn(viewModelScope, SharingStarted.Eagerly, uiStateOf(bibleImport.state.value))

    init {
        bibleImport.start()
        // Only an import that ran here asks for the card; NotNeeded never writes.
        viewModelScope.launch {
            bibleImport.state.first { it == FirstRunState.Done }
            tabsCard.markPending()
        }
    }

    fun retry() = bibleImport.retry()

    private fun uiStateOf(state: FirstRunState): FirstRunUiState = when (state) {
        FirstRunState.Checking -> FirstRunUiState.Checking
        FirstRunState.NotNeeded -> FirstRunUiState.NotNeeded
        FirstRunState.Done -> FirstRunUiState.Done
        is FirstRunState.Failed -> FirstRunUiState.Failed(failureOf(state.code))
        is FirstRunState.Running -> uiStateOf(state.progress)
    }

    private fun uiStateOf(progress: ImportProgress): FirstRunUiState = when (progress) {
        is ImportProgress.Copying -> FirstRunUiState.Copying(progress.percent)

        is ImportProgress.Preparing -> FirstRunUiState.Preparing(progress.percent)

        // A run that has ended is never reported as running.
        is ImportProgress.Done, is ImportProgress.Failed -> FirstRunUiState.Checking
    }

    private fun failureOf(code: ErrorCode): FirstRunFailure? = when (code) {
        ErrorCode.STORAGE_FULL -> FirstRunFailure.NoSpace
        ErrorCode.DATA_DAMAGED -> FirstRunFailure.Damaged
        else -> null
    }
}
