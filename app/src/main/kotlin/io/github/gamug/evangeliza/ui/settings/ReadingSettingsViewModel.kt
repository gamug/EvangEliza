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

    /** The choices that could not be saved, one for each setting; a later save of a setting replaces its entry. */
    private val unsaved = LinkedHashMap<String, suspend () -> Boolean>()

    init {
        viewModelScope.launch {
            _preview.value = try {
                getPreview()
            } catch (_: DomainException) {
                null
            }
        }
    }

    fun chooseTheme(theme: ReadingTheme) = save(THEME) { preferences.setTheme(theme) }

    fun chooseSpacing(spacing: ReadingLineSpacing) =
        save(SPACING) { preferences.setLineSpacing(spacing) }

    fun smaller() {
        style.value.fontStep.smaller()?.let { step ->
            save(SIZE) { preferences.setFontStep(step) }
        }
    }

    fun larger() {
        style.value.fontStep.larger()?.let { step ->
            save(SIZE) { preferences.setFontStep(step) }
        }
    }

    /** Tries every choice that could not be saved once more. */
    fun retry() {
        unsaved.entries.toList().forEach { (setting, choice) -> save(setting, choice) }
    }

    private fun save(setting: String, choice: suspend () -> Boolean) {
        viewModelScope.launch {
            if (choice()) {
                unsaved.remove(setting)
            } else {
                unsaved[setting] = choice
                failures.trySend(Unit)
            }
        }
    }

    private companion object {
        const val THEME = "theme"
        const val SIZE = "size"
        const val SPACING = "spacing"
    }
}
