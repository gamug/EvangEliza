package io.github.gamug.evangeliza.data.provider

import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.provider.AdapterKind
import io.github.gamug.evangeliza.testing.assertAbsent
import io.github.gamug.evangeliza.testing.assertHoldsNoKey
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.SocketPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Low entropy on purpose, so the secret scanner does not take it for a real key. */
private const val KEY = "fake-key-for-tests-redaction"
private const val CALL_TIMEOUT_MILLIS = 1_000L
private const val WAIT_MILLIS = 5_000L

/** One way for a call to fail: [prepare] sets the server up and [key] is the key sent. */
private class Failure(
    val name: String,
    val key: String = KEY,
    val prepare: (ProviderFixture) -> Unit
)

private fun status(code: Int) = Failure("HTTP $code") { it.enqueueFixture("error", code) }

private fun body(name: String, text: String) = Failure(name) { it.enqueue(body = text) }

/**
 * Every way an adapter fails for [code]. The `when` has no `else`, so a new [ErrorCode] does not
 * compile until someone decides whether a provider can raise it (FR-025).
 */
private fun failuresOf(code: ErrorCode): List<Failure> = when (code) {
    ErrorCode.AUTHENTICATION -> listOf(
        status(401),
        status(403),
        Failure("blank key", key = " ") {},
        Failure("key with a line break", key = "$KEY\n") {}
    )

    ErrorCode.RATE_LIMIT -> listOf(status(429))

    ErrorCode.SERVER -> listOf(
        status(500),
        status(503),
        body("not JSON", "<html><body>Bad gateway</body></html>"),
        body("empty body", ""),
        body("answer with the key in it", """{"choices":[],"content":[],"echo":"$KEY"}""")
    )

    ErrorCode.TIMEOUT -> listOf(
        Failure("no answer") {
            it.server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        }
    )

    ErrorCode.NETWORK -> listOf(Failure("closed port") { it.stop() })

    // A provider call never raises these: storage and validation belong to other classes.
    ErrorCode.UNKNOWN,
    ErrorCode.VALIDATION,
    ErrorCode.STORAGE,
    ErrorCode.STORAGE_FULL,
    ErrorCode.DATA_DAMAGED -> emptyList()
}

/** The key goes only in a header: no failure, answer or request body may hold it (FR-025). */
@RunWith(RobolectricTestRunner::class)
class ProviderRedactionTest {
    private fun eachFixture(block: (ProviderFixture) -> Unit) {
        AdapterKind.entries.flatMap { presetsOf(it) }.forEach { preset ->
            val fixture = ProviderFixture(
                preset,
                ProviderHttpClient.create(callTimeoutMillis = CALL_TIMEOUT_MILLIS)
            )
            try {
                block(fixture)
            } finally {
                fixture.stop()
            }
        }
    }

    private fun assertRequestHasNoKeyInTheBody(fixture: ProviderFixture, sentKey: String) {
        if (fixture.server.requestCount == 0) return
        val sent = fixture.takeRequest()
        assertAbsent("${fixture.code}: request body", sent.body.readUtf8(), sentKey)
        assertAbsent("${fixture.code}: request path", sent.path.orEmpty(), sentKey)
    }

    @Test
    fun everyFailureOfEveryCodeHoldsNoKey() {
        val driven = ErrorCode.entries.filter { failuresOf(it).isNotEmpty() }
        assertEquals(
            setOf(
                ErrorCode.AUTHENTICATION,
                ErrorCode.RATE_LIMIT,
                ErrorCode.SERVER,
                ErrorCode.TIMEOUT,
                ErrorCode.NETWORK
            ),
            driven.toSet()
        )
        driven.flatMap { code -> failuresOf(code).map { code to it } }.forEach { (code, failure) ->
            // A fresh server for each failure: one of them closes it.
            eachFixture { fixture ->
                val label = "${fixture.code} ${failure.name}"
                failure.prepare(fixture)

                val error = fixture.failureOf(failure.key)

                assertEquals(label, code, error.code)
                assertHoldsNoKey(label, error, KEY)
                assertRequestHasNoKeyInTheBody(fixture, KEY)
            }
        }
    }

    @Test
    fun theAnswerTextHoldsNoKey() = eachFixture { fixture ->
        fixture.enqueueFixture("success")

        val answer = fixture.ask(KEY)

        assertAbsent("${fixture.code}: answer", answer.text, KEY)
        assertRequestHasNoKeyInTheBody(fixture, KEY)
    }

    @Test
    fun aCancelledCallHoldsNoKey() = eachFixture { fixture ->
        fixture.server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        runBlocking {
            var outcome: Result<*>? = null
            val job = launch(Dispatchers.IO) { outcome = runCatching { fixture.askNow(KEY) } }
            val received = fixture.server.takeRequest(WAIT_MILLIS, TimeUnit.MILLISECONDS)
            assertNotNull(fixture.code, received)

            withTimeout(WAIT_MILLIS) { job.cancelAndJoin() }

            val error = outcome?.exceptionOrNull()
            assertTrue("${fixture.code}: $error", error is CancellationException)
            assertHoldsNoKey("${fixture.code} cancellation", error!!, KEY)
        }
    }
}
