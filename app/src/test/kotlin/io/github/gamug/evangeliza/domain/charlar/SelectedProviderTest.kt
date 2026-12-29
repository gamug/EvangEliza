package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.KnownSecrets
import io.github.gamug.evangeliza.domain.Secret
import io.github.gamug.evangeliza.domain.provider.ChatAnswer
import io.github.gamug.evangeliza.domain.provider.ChatRequest
import io.github.gamug.evangeliza.domain.provider.ProviderKeys
import io.github.gamug.evangeliza.domain.provider.ProviderPresets
import io.github.gamug.evangeliza.domain.provider.ProviderSelection
import io.github.gamug.evangeliza.domain.provider.UserKeyRepository
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.FakeUserKeyRepository
import io.github.gamug.evangeliza.testing.RecordingAppLogger
import io.github.gamug.evangeliza.testing.RecordingProviders
import io.github.gamug.evangeliza.testing.assertHoldsNoKey
import kotlin.coroutines.ContinuationInterceptor
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

private const val SAVED_KEY = "fake-saved-key-for-tests"
private const val NEXT_KEY = "fake-next-key-for-tests"
private val REQUEST = ChatRequest("instrucciones", "contenido")

/** Test helper: a key repository that records where it was read and can hang. */
private class WatchedKeys(private val inner: UserKeyRepository) : UserKeyRepository by inner {
    var readOn: Any? = null
    var hang = false

    override suspend fun get(providerCode: String): Secret? {
        readOn = currentCoroutineContext()[ContinuationInterceptor]
        if (hang) awaitCancellation()
        return inner.get(providerCode)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SelectedProviderTest {
    private val settings = FakeSettingsRepository()
    private val saved = FakeUserKeyRepository()
    private val watched = WatchedKeys(saved)
    private val providers = RecordingProviders()

    private fun TestScope.selected(
        io: CoroutineDispatcher = StandardTestDispatcher(testScheduler)
    ): SelectedProvider {
        val keys = ProviderKeys(
            watched,
            defaultKey = "",
            logger = RecordingAppLogger(),
            knownSecrets = KnownSecrets()
        )
        return SelectedProvider(ProviderSelection(settings), keys, providers, io)
    }

    private suspend fun failureOf(run: AskProvider): DomainException = try {
        run(REQUEST)
        fail("expected a DomainException")
        error("unreachable")
    } catch (e: DomainException) {
        e
    }

    private fun assertNothingSent() {
        assertTrue(providers.created.isEmpty())
        assertTrue(providers.requests.isEmpty())
    }

    @Test
    fun asksTheChosenProviderWithItsKey() = runTest {
        val openai = ProviderPresets.byCode("openai")!!
        ProviderSelection(settings).choose(openai)
        saved.keys["openai"] = SAVED_KEY

        val answer = selected().forRun()(REQUEST)

        assertEquals(ChatAnswer("respuesta"), answer)
        assertEquals(listOf(openai), providers.created)
        assertEquals(listOf(REQUEST), providers.requests)
        assertEquals(listOf(SAVED_KEY), providers.keys)
    }

    @Test
    fun aMissingKeyIsAuthenticationAndSendsNothing() = runTest {
        ProviderSelection(settings).choose(ProviderPresets.byCode("openai")!!)

        val error = failureOf(selected().forRun())

        assertEquals(ErrorCode.AUTHENTICATION, error.code)
        assertNothingSent()
    }

    @Test
    fun anUnreadableKeyIsAuthenticationAndSendsNothing() = runTest {
        saved.unreadable.add("deepseek")

        val error = failureOf(selected().forRun())

        assertEquals(ErrorCode.AUTHENTICATION, error.code)
        assertNothingSent()
    }

    @Test
    fun everyOtherFailureReadingTheKeyIsStorage() = runTest {
        ErrorCode.entries.filter { it != ErrorCode.AUTHENTICATION }.forEach { code ->
            saved.getFailure = code

            val error = failureOf(selected().forRun())

            assertEquals("for $code", ErrorCode.STORAGE, error.code)
            assertNothingSent()
        }
    }

    @Test
    fun aTimeoutReadingTheProviderIsStorage() = runTest {
        settings.failReads = true
        settings.readFailure = ErrorCode.TIMEOUT

        val error = failureOf(selected().forRun())

        assertEquals(ErrorCode.STORAGE, error.code)
        assertNothingSent()
    }

    @Test
    fun aProviderFailureKeepsItsCode() = runTest {
        saved.keys["deepseek"] = SAVED_KEY
        listOf(ErrorCode.TIMEOUT, ErrorCode.RATE_LIMIT).forEach { code ->
            providers.handler = { throw DomainException(code, "provider failed") }

            assertEquals(code, failureOf(selected().forRun()).code)
        }
    }

    @Test
    fun oneRunReadsTheKeyOnce() = runTest {
        saved.keys["deepseek"] = SAVED_KEY
        val run = selected().forRun()

        run(REQUEST)
        saved.keys["deepseek"] = NEXT_KEY
        run(REQUEST)

        assertEquals(listOf(SAVED_KEY, SAVED_KEY), providers.keys)
        assertEquals(1, providers.created.size)
    }

    @Test
    fun aNewRunReadsAChangedKey() = runTest {
        saved.keys["deepseek"] = SAVED_KEY
        val selected = selected()
        selected.forRun()(REQUEST)

        saved.keys["deepseek"] = NEXT_KEY
        selected.forRun()(REQUEST)

        assertEquals(listOf(SAVED_KEY, NEXT_KEY), providers.keys)
    }

    @Test
    fun creatingARunReadsNothing() = runTest {
        selected().forRun()

        assertEquals(0, settings.reads)
        assertNull(watched.readOn)
    }

    @Test
    fun theKeyIsReadOnTheIoDispatcher() = runTest {
        saved.keys["deepseek"] = SAVED_KEY
        val io = StandardTestDispatcher(testScheduler)

        selected(io).forRun()(REQUEST)

        assertSame(io, watched.readOn)
    }

    @Test
    fun aDeadlineDuringTheReadIsCancellation() = runTest {
        watched.hang = true
        val run = selected().forRun()
        val finished = CompletableDeferred<Boolean>()

        val result = withTimeoutOrNull(1_000L) {
            try {
                run(REQUEST)
            } finally {
                finished.complete(true)
            }
        }

        assertNull(result)
        assertTrue(finished.isCompleted)
        assertNothingSent()
    }

    @Test
    fun noFailureHoldsTheKey() = runTest {
        saved.keys["deepseek"] = SAVED_KEY
        val failures = mutableListOf<DomainException>()

        saved.getFailure = ErrorCode.AUTHENTICATION
        failures.add(failureOf(selected().forRun()))
        saved.getFailure = ErrorCode.TIMEOUT
        failures.add(failureOf(selected().forRun()))
        saved.getFailure = null
        providers.handler = { throw DomainException(ErrorCode.SERVER, "provider failed") }
        failures.add(failureOf(selected().forRun()))

        failures.forEach { assertHoldsNoKey("failure ${it.code}", it, SAVED_KEY) }
    }
}
