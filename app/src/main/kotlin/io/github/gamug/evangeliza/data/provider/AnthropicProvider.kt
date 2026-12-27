package io.github.gamug.evangeliza.data.provider

import io.github.gamug.evangeliza.domain.Secret
import io.github.gamug.evangeliza.domain.provider.AiProvider
import io.github.gamug.evangeliza.domain.provider.ChatAnswer
import io.github.gamug.evangeliza.domain.provider.ChatRequest
import io.github.gamug.evangeliza.domain.provider.ProviderPreset
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val API_VERSION = "2026-10-21"

/** Approved by the user on 2026-12-27. The API requires a limit, and thinking counts toward it. */
private const val MAX_TOKENS = 4096
private const val TEXT_BLOCK = "text"
private const val FINISHED = "end_turn"

// No defaults: a field equal to its default is not sent.
@Serializable
private data class MessagesRequest(
    val model: String,
    @SerialName("max_tokens") val maxTokens: Int,
    val system: String,
    val messages: List<UserMessage>
)

@Serializable
private data class UserMessage(val role: String, val content: String)

@Serializable
private data class MessagesResponse(
    val content: List<ContentBlock> = emptyList(),
    @SerialName("stop_reason") val stopReason: String? = null
)

@Serializable
private data class ContentBlock(val type: String? = null, val text: String? = null)

/** Data layer (adr-007): the adapter for Anthropic Claude. */
internal class AnthropicProvider(
    private val preset: ProviderPreset,
    private val http: ProviderHttp
) : AiProvider {
    override suspend fun ask(request: ChatRequest, key: Secret): ChatAnswer {
        val headers = mapOf(
            "x-api-key" to key.headerValue(),
            "anthropic-version" to API_VERSION
        )
        val body = providerJson.encodeToString(
            MessagesRequest(
                preset.model,
                MAX_TOKENS,
                request.instructions,
                listOf(UserMessage("user", request.content))
            )
        )
        val answer = decodeAnswer<MessagesResponse>(http.post(preset.url, headers, body))
        // Other blocks, such as thinking, are not part of the answer.
        val text = answer.content.filter { it.type == TEXT_BLOCK }
            .joinToString("") { it.text.orEmpty() }
        if (text.isBlank()) throw unreadableAnswer()
        return ChatAnswer(text, truncated = answer.stopReason != FINISHED)
    }
}
