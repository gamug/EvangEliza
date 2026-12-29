package io.github.gamug.evangeliza.domain.provider

import io.github.gamug.evangeliza.domain.settings.SettingKeys
import io.github.gamug.evangeliza.domain.settings.SettingsRepository

/**
 * Domain layer (FR-023): the only entry point to the provider the Reader chose.
 *
 * Both calls fail with a DomainException coded STORAGE when the store fails, so a question is
 * never sent to a provider the Reader did not choose. Callers use it off the main thread.
 */
class ProviderSelection(private val settings: SettingsRepository) {
    /** The stored provider, or DeepSeek when none is stored or its code is unknown. */
    suspend fun current(): ProviderPreset =
        settings.get(SettingKeys.AiProviderKey) ?: ProviderPresets.default

    /** Saves [preset] as the provider to use. */
    suspend fun choose(preset: ProviderPreset) = settings.set(SettingKeys.AiProviderKey, preset)
}
