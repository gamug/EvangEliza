package io.github.gamug.evangeliza.data.provider

import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.provider.AdapterKind
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.Dns
import okhttp3.OkHttpClient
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

/**
 * The contract every provider adapter meets (FR-021, FR-023, FR-025). The fixtures are written by
 * hand from the documented shapes; they are not live recordings.
 */
@RunWith(RobolectricTestRunner::class)
abstract class ProviderContractTest(private val kind: AdapterKind) {
    /** Readable answers with the text "ok" whose end is missing, unknown or not normal. */
    protected abstract val unfinishedBodies: List<String>

    /** Readable JSON without any answer text. */
    protected abstract val emptyBodies: List<String>

    /** JSON that is cut in the middle of [ANSWER_TEXT]. */
    protected abstract val malformedBody: String

    private fun shortCall() = ProviderHttpClient.create(callTimeoutMillis = SHORT_CALL_MILLIS)

    private fun eachPreset(
        client: () -> OkHttpClient = { ProviderHttpClient.create() },
        block: (ProviderFixture) -> Unit
    ) = eachPresetOf(kind, client, block)

    @Test
    fun aCompleteAnswerIsReturned() = eachPreset { fixture ->
        fixture.enqueueFixture("success")

        val answer = fixture.ask()

        assertEquals(fixture.code, ANSWER_TEXT, answer.text)
        assertFalse(fixture.code, answer.truncated)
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
        unfinishedBodies.forEach { body ->
            fixture.enqueue(body = body)

            val answer = fixture.ask()

            assertEquals("${fixture.code} $body", "ok", answer.text)
            assertTrue("${fixture.code} $body", answer.truncated)
        }
    }

    @Test
    fun anEmptyAnswerIsAServerError() = eachPreset { fixture ->
        fixture.enqueueFixture("empty")
        fixture.assertFails(ErrorCode.SERVER)
        emptyBodies.forEach { body ->
            fixture.enqueue(body = body)
            fixture.assertFails(ErrorCode.SERVER)
        }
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
        listOf(400, 402, 404, 413, 500, 503, 504, 529).forEach { status ->
            fixture.enqueueFixture("error", status)
            fixture.assertFails(ErrorCode.SERVER)
        }
    }

    @Test
    fun anUnreadableBodyIsAServerError() = eachPreset { fixture ->
        val bodies = listOf(malformedBody, "", "<html><body>Bad gateway</body></html>")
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
        presetsOf(kind).forEach { preset ->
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
