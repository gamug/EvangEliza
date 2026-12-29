package io.github.gamug.evangeliza.testing

import io.github.gamug.evangeliza.domain.Secret
import io.github.gamug.evangeliza.domain.provider.AiProvider
import io.github.gamug.evangeliza.domain.provider.AiProviderFactory
import io.github.gamug.evangeliza.domain.provider.ChatAnswer
import io.github.gamug.evangeliza.domain.provider.ChatRequest
import io.github.gamug.evangeliza.domain.provider.ProviderPreset

/** Test helper: records the presets it creates and the requests and keys its providers get. */
class RecordingProviders : AiProviderFactory {
    val created = mutableListOf<ProviderPreset>()
    val requests = mutableListOf<ChatRequest>()
    val keys = mutableListOf<String>()
    var handler: suspend (ChatRequest) -> ChatAnswer = { ChatAnswer("respuesta") }

    override fun create(preset: ProviderPreset): AiProvider {
        created.add(preset)
        return object : AiProvider {
            override suspend fun ask(request: ChatRequest, key: Secret): ChatAnswer {
                requests.add(request)
                keys.add(key.reveal())
                return handler(request)
            }
        }
    }
}
