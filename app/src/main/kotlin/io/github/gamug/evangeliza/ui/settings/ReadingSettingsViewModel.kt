package io.github.gamug.evangeliza.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.reading.GetPreviewPassage
import io.github.gamug.evangeliza.domain.reading.PreviewPassage
import io.github.gamug.evangeliza.domain.settings.ReadingLineSpacing
import io.github.gamug.evangeliza.domain.settings.ReadingPreferences
import io.github.gamug.evangeliza.domain.settings.ReadingStyle
import io.github.gamug.evangeliza.domain.settings.ReadingTheme
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** S-19: the reading style, its preview, and the report of a choice that could not be saved. */
class ReadingSettingsViewModel(
    private val preferences: ReadingPreferences,
    getPreview: GetPreviewPassage
) : ViewModel() {
    /** The style in force; the default one while it is still being loaded. */
    val style: StateFlow<ReadingStyle> = preferences.style
        .map { it ?: ReadingStyle.Default }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            preferences.style.value ?: ReadingStyle.Default
        )

    private val _preview = MutableStateFlow<PreviewPassage?>(null)

    /** The preview text; null when it cannot be read, and the card is then not shown. */
    val preview: StateFlow<PreviewPassage?> = _preview.asStateFlow()

    private val failures = Channel<Unit>(Channel.CONFLATED)

    /** One event for each choice that could not be saved. */
    val saveFailed: Flow<Unit> = failures.receiveAsFlow()

    private var lastChoice: (suspend () -> Boolean)? = null

    init {
        viewModelScope.launch {
            _preview.value = try {
                getPreview()
            } catch (_: DomainException) {
                null
            }
        }
    }

    fun chooseTheme(theme: ReadingTheme) = save { preferences.setTheme(theme) }

    fun chooseSpacing(spacing: ReadingLineSpacing) = save { preferences.setLineSpacing(spacing) }

    fun smaller() {
        style.value.fontStep.smaller()?.let { step -> save { preferences.setFontStep(step) } }
    }

    fun larger() {
        style.value.fontStep.larger()?.let { step -> save { preferences.setFontStep(step) } }
    }

    /** Tries the choice that could not be saved once more. */
    fun retry() {
        lastChoice?.let { save(it) }
    }

    private fun save(choice: suspend () -> Boolean) {
        viewModelScope.launch {
            if (choice()) {
                lastChoice = null
            } else {
                lastChoice = choice
                failures.trySend(Unit)
            }
        }
    }
}
