package io.github.gamug.evangeliza.data.provider

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.Secret
import io.github.gamug.evangeliza.domain.provider.AdapterKind
import io.github.gamug.evangeliza.domain.provider.AiProvider
import io.github.gamug.evangeliza.domain.provider.ChatAnswer
import io.github.gamug.evangeliza.domain.provider.ChatRequest
import io.github.gamug.evangeliza.domain.provider.ProviderPreset
import io.github.gamug.evangeliza.domain.provider.ProviderPresets
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue

/** Low entropy on purpose, so the secret scanner does not take it for a real key. */
internal const val FAKE_KEY = "fake-key-fake-key"
internal const val INSTRUCTIONS = "instructions-marker-31"
internal const val QUESTION = "question-marker-31"
internal const val ERROR_MARKER = "error-body-marker"

/** The text in every `success.json` fixture. */
internal const val ANSWER_TEXT = "Dios amó tanto al mundo que dio a su Hijo único [v:43-3-16]."

/** The first words of every `truncated.json` fixture. */
internal const val PARTIAL_TEXT = "Dios amó tanto al mundo que dio"

private const val ASK_TIMEOUT_MILLIS = 30_000L
private const val OPENAI_COMPATIBLE_PRESETS = 3
private const val ANTHROPIC_PRESETS = 1

/** Test helper: the presets served by the adapter of [kind]; their number is fixed. */
internal fun presetsOf(kind: AdapterKind): List<ProviderPreset> {
    val expected = when (kind) {
        AdapterKind.OPENAI_COMPATIBLE -> OPENAI_COMPATIBLE_PRESETS
        AdapterKind.ANTHROPIC -> ANTHROPIC_PRESETS
    }
    return ProviderPresets.all.filter { it.adapter == kind }
        .also { assertEquals("presets of $kind", expected, it.size) }
}

/** Test helper: runs [block] once per preset of [kind], each with its own server. */
internal fun eachPresetOf(
    kind: AdapterKind,
    client: () -> OkHttpClient = { ProviderHttpClient.create() },
    block: (ProviderFixture) -> Unit
) {
    presetsOf(kind).forEach { preset ->
        val fixture = ProviderFixture(preset, client())
        try {
            block(fixture)
        } finally {
            fixture.stop()
        }
    }
}

/**
 * Test helper: a local server and an adapter that sends to it with the path of the real preset.
 * [host] replaces the host of the address, for the test that needs a name instead of an address.
 */
internal class ProviderFixture(
    val preset: ProviderPreset,
    client: OkHttpClient = ProviderHttpClient.create(),
    host: String? = null
) {
    val server = MockWebServer().also { it.start() }
    val code: String get() = preset.code
    val path: String = preset.url.toHttpUrl().encodedPath
    private val provider: AiProvider
    private var stopped = false

    init {
        val url = server.url(path).newBuilder().apply { if (host != null) host(host) }.build()
        val target = preset.copy(url = url.toString())
        val http = ProviderHttp(lazy { client }, Dispatchers.IO)
        provider = when (preset.adapter) {
            AdapterKind.OPENAI_COMPATIBLE -> OpenAiCompatibleProvider(target, http)
            AdapterKind.ANTHROPIC -> AnthropicProvider(target, http)
        }
    }

    val request = ChatRequest(INSTRUCTIONS, QUESTION)

    fun resource(name: String): String {
        val stream = ProviderFixture::class.java.getResourceAsStream("/provider/$code/$name.json")
        return requireNotNull(stream) { "missing fixture $code/$name" }.use {
            it.readBytes().decodeToString()
        }
    }

    fun enqueue(status: Int = 200, body: String = ""): MockResponse =
        MockResponse().setResponseCode(status).setBody(body).also { server.enqueue(it) }

    fun enqueueFixture(name: String, status: Int = 200) = enqueue(status, resource(name))

    suspend fun askNow(key: String = FAKE_KEY): ChatAnswer = provider.ask(request, Secret(key))

    fun ask(key: String = FAKE_KEY): ChatAnswer =
        runBlocking { withTimeout(ASK_TIMEOUT_MILLIS) { askNow(key) } }

    /** Runs [block] and returns the [DomainException] it must throw. */
    fun failure(block: suspend () -> Unit): DomainException {
        val error = runCatching { runBlocking { withTimeout(ASK_TIMEOUT_MILLIS) { block() } } }
            .exceptionOrNull()
        assertTrue("$code: expected a DomainException but got $error", error is DomainException)
        return error as DomainException
    }

    fun failureOf(key: String = FAKE_KEY): DomainException = failure { askNow(key) }

    fun assertFails(expected: ErrorCode, key: String = FAKE_KEY) {
        val error = failureOf(key)
        assertEquals("$code: error code", expected, error.code)
        assertClean(error, key)
    }

    fun takeRequest(): RecordedRequest =
        requireNotNull(server.takeRequest(WAIT_SECONDS, TimeUnit.SECONDS)) { "$code: no request" }

    /** The error has no cause and nothing from the key, the request or the answer (FR-025). */
    fun assertClean(error: DomainException, vararg extra: String) {
        assertNull("$code: cause", error.cause)
        val trace = error.stackTraceToString()
        val secrets =
            listOf(FAKE_KEY, INSTRUCTIONS, QUESTION, ANSWER_TEXT, PARTIAL_TEXT, ERROR_MARKER)
        (secrets + extra).filter { it.isNotBlank() }.forEach {
            assertFalse("$code: the error holds <$it>", it in trace)
        }
    }

    fun assertRequestCount(expected: Int) =
        assertEquals("$code: requests", expected, server.requestCount)

    fun stop() {
        if (stopped) return
        stopped = true
        server.shutdown()
    }

    private companion object {
        const val WAIT_SECONDS = 5L
    }
}
