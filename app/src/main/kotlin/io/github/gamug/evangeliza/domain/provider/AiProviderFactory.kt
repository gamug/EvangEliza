package io.github.gamug.evangeliza.domain.provider

/** Domain layer (adr-007): the adapter that speaks the API format of a preset. */
fun interface AiProviderFactory {
    fun create(preset: ProviderPreset): AiProvider
}
