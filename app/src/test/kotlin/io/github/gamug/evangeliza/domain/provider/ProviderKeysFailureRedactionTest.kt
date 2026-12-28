package io.github.gamug.evangeliza.domain.provider

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.KnownSecrets
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.testing.FakeUserKeyRepository
import io.github.gamug.evangeliza.testing.RecordingLogSink
import io.github.gamug.evangeliza.testing.assertAbsent
import io.github.gamug.evangeliza.testing.assertHoldsNoKey
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

private const val KEY = "fake-key-for-tests-redaction"

/**
 * Every failure of [ProviderKeys] holds no key, in the error or in the log (FR-025). The logger
 * here knows no secret, so only the code itself can keep the key out.
 */
class ProviderKeysFailureRedactionTest {
    private val sink = RecordingLogSink()
    private val repository = FakeUserKeyRepository()
    private val preset = ProviderPresets.default
    private val keys =
        ProviderKeys(repository, "", logger = RedactingLogger(sink), knownSecrets = KnownSecrets())

    private fun storageFailure(): () -> Unit {
        repository.failPuts = true
        return { runBlocking { keys.save(preset, " $KEY ") } }
    }

    /** A saved key that the phone can no longer read, after the key was seen once. */
    private fun unreadableFailure(): () -> Unit {
        repository.failPuts = false
        runBlocking { keys.save(preset, KEY) }
        repository.unreadable.add(preset.code)
        return { runBlocking { keys.resolve(preset) } }
    }

    /**
     * What [ProviderKeys] does for [code], or null when it never raises it. The `when` has no
     * `else`, so a new [ErrorCode] does not compile until someone decides.
     */
    private fun failureOf(code: ErrorCode): (() -> Unit)? = when (code) {
        ErrorCode.STORAGE -> storageFailure()

        ErrorCode.AUTHENTICATION -> unreadableFailure()

        ErrorCode.UNKNOWN,
        ErrorCode.VALIDATION,
        ErrorCode.NETWORK,
        ErrorCode.STORAGE_FULL,
        ErrorCode.DATA_DAMAGED,
        ErrorCode.TIMEOUT,
        ErrorCode.RATE_LIMIT,
        ErrorCode.SERVER -> null
    }

    @Test
    fun everyFailureOfEveryCodeHoldsNoKey() {
        val raised = ErrorCode.entries.filter { code ->
            val action = failureOf(code) ?: return@filter false
            val error = assertThrows(DomainException::class.java) { action() }

            assertEquals(code, error.code)
            assertHoldsNoKey("keys ${code.code}", error, KEY)
            true
        }

        assertEquals(setOf(ErrorCode.STORAGE, ErrorCode.AUTHENTICATION), raised.toSet())
    }

    @Test
    fun anUnreadableSavedKeyLogsNoKey() = runBlocking {
        keys.save(preset, KEY)
        repository.unreadable.add(preset.code)

        assertEquals(KeySource.UNREADABLE, keys.source(preset))

        assertEquals(1, sink.entries.size)
        sink.entries.forEach { assertAbsent("log", "${it.tag}\n${it.text}", KEY) }
    }

    @Test
    fun aMissingKeyHoldsNoKey() {
        val openai = ProviderPresets.byCode("openai")!!

        val error = assertThrows(DomainException::class.java) {
            runBlocking { keys.resolve(openai) }
        }

        assertHoldsNoKey("missing", error, KEY)
    }
}
