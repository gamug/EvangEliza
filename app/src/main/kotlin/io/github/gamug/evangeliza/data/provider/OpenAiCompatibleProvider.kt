package io.github.gamug.evangeliza.data.provider

import io.github.gamug.evangeliza.domain.Secret
import io.github.gamug.evangeliza.domain.provider.AiProvider
import io.github.gamug.evangeliza.domain.provider.ChatAnswer
import io.github.gamug.evangeliza.domain.provider.ChatRequest
import io.github.gamug.evangeliza.domain.provider.ProviderPreset
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

private const val FINISHED = "stop"

@Serializable
private data class CompletionRequest(
    val model: String,
    val messages: List<RequestMessage>,
    // No default: a field equal to its default is not sent.
    val stream: Boolean
)

@Serializable
private data class RequestMessage(val role: String, val content: String)

@Serializable
private data class CompletionResponse(val choices: List<Choice> = emptyList())

@Serializable
private data class Choice(
    val message: AnswerMessage? = null,
    @SerialName("finish_reason") val finishReason: String? = null
)

@Serializable
private data class AnswerMessage(val content: String? = null)

/** Data layer (adr-007): the adapter for DeepSeek, OpenAI and Gemini. */
internal class OpenAiCompatibleProvider(
    private val preset: ProviderPreset,
    private val http: ProviderHttp
) : AiProvider {
    override suspend fun ask(request: ChatRequest, key: Secret): ChatAnswer {
        val headers = mapOf("Authorization" to "Bearer ${key.headerValue()}")
        val body = providerJson.encodeToString(
            CompletionRequest(
                preset.model,
                listOf(
                    RequestMessage("system", request.instructions),
                    RequestMessage("user", request.content)
                ),
                stream = false
            )
        )
        val answer = decodeAnswer<CompletionResponse>(http.post(preset.url, headers, body))
        val choice = answer.choices.firstOrNull() ?: throw unreadableAnswer()
        val text = choice.message?.content
        if (text.isNullOrBlank()) throw unreadableAnswer()
        return ChatAnswer(text, truncated = choice.finishReason != FINISHED)
    }
}
