package io.github.gamug.evangeliza.data.provider

import io.github.gamug.evangeliza.domain.provider.AdapterKind
import io.github.gamug.evangeliza.domain.provider.AiProvider
import io.github.gamug.evangeliza.domain.provider.AiProviderFactory
import io.github.gamug.evangeliza.domain.provider.ProviderPreset
import kotlinx.coroutines.CoroutineDispatcher
import okhttp3.OkHttpClient

/** Data layer (adr-007): every adapter shares one HTTP client, built on the first request. */
internal class DefaultAiProviderFactory(
    io: CoroutineDispatcher,
    newClient: () -> OkHttpClient = { ProviderHttpClient.create() }
) : AiProviderFactory {
    private val http = ProviderHttp(lazy(newClient), io)

    override fun create(preset: ProviderPreset): AiProvider = when (preset.adapter) {
        AdapterKind.OPENAI_COMPATIBLE -> OpenAiCompatibleProvider(preset, http)
        AdapterKind.ANTHROPIC -> AnthropicProvider(preset, http)
    }
}
