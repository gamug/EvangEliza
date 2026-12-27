package io.github.gamug.evangeliza.data.provider

import io.github.gamug.evangeliza.domain.ErrorCode
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.Dns
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.SocketPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val SHORT_CALL_MILLIS = 200L
private const val STALL_SECONDS = 1L
private const val WAIT_MILLIS = 5_000L
private const val BLANK_TEXT = """{"choices":[{"message":{"content":"   "}}]}"""

/**
 * Contract tests of the OpenAI-compatible adapter for DeepSeek, OpenAI and Gemini. The fixtures are
 * written by hand from the documented shapes; they are not live recordings (FR-023, FR-025).
 */
@RunWith(RobolectricTestRunner::class)
class OpenAiCompatibleProviderTest {
    private fun shortCall() = ProviderHttpClient.create(callTimeoutMillis = SHORT_CALL_MILLIS)

    private fun ProviderFixture.assertFails(expected: ErrorCode, key: String = FAKE_KEY) {
        val error = failureOf(key)
        assertEquals("$code: error code", expected, error.code)
        assertClean(error, key)
    }

    private fun message(role: String, content: String) = buildJsonObject {
        put("role", role)
        put("content", content)
    }

    @Test
    fun aCompleteAnswerIsReturned() = eachPreset { fixture ->
        fixture.enqueueFixture("success")

        val answer = fixture.ask()

        assertEquals(fixture.code, ANSWER_TEXT, answer.text)
        assertFalse(fixture.code, answer.truncated)
    }

    @Test
    fun theRequestHasTheDocumentedShape() = eachPreset { fixture ->
        fixture.enqueueFixture("success")
        fixture.ask()

        val sent = fixture.takeRequest()

        assertEquals(fixture.code, "POST", sent.method)
        assertEquals(fixture.code, fixture.path, sent.requestUrl?.encodedPath)
        assertEquals(fixture.code, "Bearer $FAKE_KEY", sent.getHeader("Authorization"))
        assertEquals(fixture.code, "application/json", sent.getHeader("Content-Type"))
        assertEquals(fixture.code, "Evangeliza", sent.getHeader("User-Agent"))
        val expected = buildJsonObject {
            put("model", fixture.preset.model)
            putJsonArray("messages") {
                add(message("system", INSTRUCTIONS))
                add(message("user", QUESTION))
            }
            put("stream", false)
        }
        assertEquals(fixture.code, expected, Json.parseToJsonElement(sent.body.readUtf8()))
    }

    @Test
    fun aCutOffAnswerIsMarkedTruncated() = eachPreset { fixture ->
        fixture.enqueueFixture("truncated")

        val answer = fixture.ask()

        assertEquals(fixture.code, PARTIAL_TEXT, answer.text)
        assertTrue(fixture.code, answer.truncated)
    }

    @Test
    fun aMissingOrUnknownFinishReasonIsMarkedTruncated() = eachPreset { fixture ->
        val reasons = listOf(
            "",
            ",\"finish_reason\":null",
            ",\"finish_reason\":\"content_filter\"",
            ",\"finish_reason\":\"something_new\""
        )
        reasons.forEach { reason ->
            fixture.enqueue(body = """{"choices":[{"message":{"content":"ok"}$reason}]}""")

            val answer = fixture.ask()

            assertEquals("${fixture.code} $reason", "ok", answer.text)
            assertTrue("${fixture.code} $reason", answer.truncated)
        }
    }

    @Test
    fun anEmptyAnswerIsAServerError() = eachPreset { fixture ->
        fixture.enqueueFixture("empty")
        fixture.assertFails(ErrorCode.SERVER)
        fixture.enqueue(body = """{"choices":[]}""")
        fixture.assertFails(ErrorCode.SERVER)
        fixture.enqueue(body = BLANK_TEXT)
        fixture.assertFails(ErrorCode.SERVER)
    }

    @Test
    fun aRejectedKeyIsAnAuthenticationError() = eachPreset { fixture ->
        listOf(401, 403).forEach { status ->
            fixture.enqueueFixture("error", status)
            fixture.assertFails(ErrorCode.AUTHENTICATION)
        }
    }

    @Test
    fun tooManyRequestsIsARateLimitError() = eachPreset { fixture ->
        fixture.enqueueFixture("error", 429)

        fixture.assertFails(ErrorCode.RATE_LIMIT)
    }

    @Test
    fun anyOtherStatusIsAServerError() = eachPreset { fixture ->
        listOf(400, 402, 404, 500, 503).forEach { status ->
            fixture.enqueueFixture("error", status)
            fixture.assertFails(ErrorCode.SERVER)
        }
    }

    @Test
    fun anUnreadableBodyIsAServerError() = eachPreset { fixture ->
        val bodies = listOf(
            """{"choices":[{"message":{"content":"$ANSWER_TEXT""",
            "",
            "<html><body>Bad gateway</body></html>"
        )
        bodies.forEach { body ->
            fixture.enqueue(body = body)
            fixture.assertFails(ErrorCode.SERVER)
        }
    }

    @Test
    fun aRedirectIsNotFollowed() = eachPreset { fixture ->
        fixture.server.enqueue(
            MockResponse().setResponseCode(302).setHeader("Location", fixture.server.url("/other"))
        )
        fixture.enqueueFixture("success")

        fixture.assertFails(ErrorCode.SERVER)

        fixture.assertRequestCount(1)
    }

    @Test
    fun noAnswerInTimeIsATimeout() = eachPreset(::shortCall) { fixture ->
        fixture.server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))

        fixture.assertFails(ErrorCode.TIMEOUT)
    }

    @Test
    fun aBodyThatStallsIsATimeout() = eachPreset(::shortCall) { fixture ->
        // The server keeps a copy of what is enqueued, so the delay is set before enqueueing.
        fixture.server.enqueue(
            MockResponse()
                .setBody(fixture.resource("success"))
                .setBodyDelay(STALL_SECONDS, TimeUnit.SECONDS)
        )

        fixture.assertFails(ErrorCode.TIMEOUT)
    }

    @Test
    fun aClosedPortIsANetworkError() = eachPreset { fixture ->
        fixture.stop()

        fixture.assertFails(ErrorCode.NETWORK)
    }

    @Test
    fun anUnknownHostIsANetworkError() {
        val noDns = ProviderHttpClient.create().newBuilder()
            .dns(Dns { throw UnknownHostException("no such host") })
            .build()
        openAiPresets().forEach { preset ->
            val fixture = ProviderFixture(preset, noDns, host = "provider.invalid")
            try {
                fixture.enqueueFixture("success")

                fixture.assertFails(ErrorCode.NETWORK)
                fixture.assertRequestCount(0)
            } finally {
                fixture.stop()
            }
        }
    }

    @Test
    fun aDroppedConnectionIsANetworkErrorAndIsNotResent() = eachPreset { fixture ->
        fixture.server.enqueue(
            MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST)
        )
        fixture.enqueueFixture("success")

        fixture.assertFails(ErrorCode.NETWORK)

        fixture.assertRequestCount(1)
    }

    @Test
    fun aBlankKeySendsNothing() = eachPreset { fixture ->
        listOf("", "  ").forEach { key ->
            fixture.assertFails(ErrorCode.AUTHENTICATION, key)
        }

        fixture.assertRequestCount(0)
    }

    @Test
    fun aKeyWithInvalidCharactersSendsNothing() = eachPreset { fixture ->
        val keys = listOf("fake-key\nfake-key", "fake-key-fake-key\n", "fake key", "fake-keyñ")
        keys.forEach { key ->
            fixture.assertFails(ErrorCode.AUTHENTICATION, key)
        }

        fixture.assertRequestCount(0)
    }

    @Test
    fun cancellingStopsTheCallAndIsRethrown() = eachPreset { fixture ->
        fixture.server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        runBlocking {
            var outcome: Result<*>? = null
            val job = launch(Dispatchers.IO) { outcome = runCatching { fixture.askNow() } }
            assertNotNull(fixture.code, fixture.takeRequest())

            withTimeout(WAIT_MILLIS) { job.cancelAndJoin() }

            val error = outcome?.exceptionOrNull()
            assertTrue("${fixture.code}: $error", error is CancellationException)
        }
    }
}
