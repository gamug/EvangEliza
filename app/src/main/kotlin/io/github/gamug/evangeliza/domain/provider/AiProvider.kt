package io.github.gamug.evangeliza.domain.provider

import io.github.gamug.evangeliza.domain.Secret

/** Domain layer: one question to a provider; [content] is the question with its tagged verses. */
data class ChatRequest(val instructions: String, val content: String)

/**
 * Domain layer: the text a provider answered; [truncated] is true when the provider did not
 * report a normal end, so the text may be incomplete.
 */
data class ChatAnswer(val text: String, val truncated: Boolean = false)

/** Domain layer (adr-007): asks one AI provider; there is one implementation per API format. */
interface AiProvider {
    /**
     * Sends [request] with [key] and returns the answer.
     *
     * A failure is a [DomainException][io.github.gamug.evangeliza.domain.DomainException] with the
     * code NETWORK (offline or the connection failed), AUTHENTICATION (key missing or rejected), RATE_LIMIT, TIMEOUT
     * (60 seconds, FR-021) or SERVER (any other failure or an unreadable answer). Its message and
     * cause never hold the key, the request or the answer (FR-025). Cancellation is rethrown.
     */
    suspend fun ask(request: ChatRequest, key: Secret): ChatAnswer
}
