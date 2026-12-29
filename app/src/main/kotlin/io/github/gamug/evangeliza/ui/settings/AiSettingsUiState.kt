package io.github.gamug.evangeliza.ui.settings

import io.github.gamug.evangeliza.domain.provider.KeySource
import io.github.gamug.evangeliza.domain.provider.ProviderPreset

/** What S-21 shows. */
sealed interface AiSettingsState {
    /** Before the first read ends: only the top bar shows (no loading state, answer 16). */
    data object Loading : AiSettingsState

    /**
     * The page. [selected] is null when the stored provider could not be read (none is marked);
     * [keySource] is null when it or the key could not be read (no status line). [typedKey] prints
     * as a mask, so no text of this state holds a key.
     */
    data class Ready(
        val selected: ProviderPreset?,
        val keySource: KeySource?,
        val keyRejected: Boolean,
        val typedKey: TypedKey,
        val revealed: Boolean,
        val confirmingRemove: Boolean
    ) : AiSettingsState {
        /** The field and its buttons work only when both the provider and its key were read. */
        val controlsEnabled: Boolean get() = selected != null && keySource != null

        /** A blank text would remove the key, so it cannot be saved. */
        val canSave: Boolean get() = controlsEnabled && !typedKey.isBlank

        /** An unreadable key can be removed too (answer 19). */
        val canRemove: Boolean
            get() = keySource == KeySource.USER || keySource == KeySource.UNREADABLE
    }
}

/** One notice of S-21. */
sealed interface AiSettingsEvent {
    data class ProviderChosen(val preset: ProviderPreset) : AiSettingsEvent

    data object KeySaved : AiSettingsEvent

    data object SaveFailed : AiSettingsEvent
}
