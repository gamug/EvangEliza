package io.github.gamug.evangeliza.data.provider

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.Secret
import java.io.IOException
import java.io.InterruptedIOException
import kotlinx.serialization.json.Json

private const val UNAUTHORIZED = 401
private const val FORBIDDEN = 403
private const val TOO_MANY_REQUESTS = 429
private const val FIRST_HEADER_CHAR = '!'
private const val LAST_HEADER_CHAR = '~'

/** Unknown fields are ignored, so a provider can add one (adr-021). Defaults are not sent. */
internal val providerJson = Json { ignoreUnknownKeys = true }

/** The key, checked before it goes into a header: OkHttp's own error could quote it (FR-025). */
internal fun Secret.headerValue(): String {
    val value = reveal()
    if (value.isBlank() || value.any { it !in FIRST_HEADER_CHAR..LAST_HEADER_CHAR }) {
        throw DomainException(ErrorCode.AUTHENTICATION, "The provider key is missing or malformed")
    }
    return value
}

internal fun statusFailure(status: Int): DomainException {
    val code = when (status) {
        UNAUTHORIZED, FORBIDDEN -> ErrorCode.AUTHENTICATION
        TOO_MANY_REQUESTS -> ErrorCode.RATE_LIMIT
        else -> ErrorCode.SERVER
    }
    return DomainException(code, "The provider answered with HTTP status $status")
}

/** [error] is not attached as cause: its message can quote bytes of the answer (FR-025). */
internal fun connectionFailure(error: IOException): DomainException =
    if (error is InterruptedIOException) {
        DomainException(ErrorCode.TIMEOUT, "The provider did not answer in time")
    } else {
        DomainException(ErrorCode.NETWORK, "The connection to the provider failed")
    }

internal fun unreadableAnswer() =
    DomainException(ErrorCode.SERVER, "The provider sent no readable answer")

/** The parser's error is dropped because it quotes the answer (FR-025). */
internal inline fun <reified T> decodeAnswer(body: String): T = try {
    providerJson.decodeFromString<T>(body)
} catch (_: IllegalArgumentException) {
    throw unreadableAnswer()
}
