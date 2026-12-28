package io.github.gamug.evangeliza.domain.provider

import io.github.gamug.evangeliza.domain.KnownSecrets
import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.testing.FakeUserKeyRepository
import io.github.gamug.evangeliza.testing.RecordingLogSink
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val USER_KEY = "fake-key-for-tests-redaction"
private const val OLD_KEY = "fake-old-key-for-tests-redaction"
private const val DEFAULT_KEY = "fake-default-key-for-tests-redaction"

/** The registry that [ProviderKeys] fills is the one the logger masks with (FR-025). */
class ProviderKeysRedactionTest {
    private val sink = RecordingLogSink()
    private val knownSecrets = KnownSecrets()
    private val logger = RedactingLogger(sink, knownSecrets::snapshot)
    private val repository = FakeUserKeyRepository()
    private val preset = ProviderPresets.default

    private fun keys(defaultKey: String = DEFAULT_KEY) =
        ProviderKeys(repository, defaultKey, logger = logger, knownSecrets = knownSecrets)

    /** Logs [key] in the message, the tag, a field and an exception, then returns what was written. */
    private fun logEverywhere(key: String): String {
        val failure = IllegalStateException("failed with $key", RuntimeException("cause $key"))
        logger.log(LogLevel.ERROR, "tag-$key", "message $key", mapOf("field" to key), failure)
        return sink.entries.last().let { "${it.tag}\n${it.text}" }
    }

    private fun assertMasked(key: String) {
        val written = logEverywhere(key)

        assertFalse("the log holds <$key>", key in written)
        assertTrue(written.contains("***"))
    }

    @Test
    fun theDefaultKeyIsMaskedFromTheStart() {
        keys()

        assertMasked(DEFAULT_KEY)
    }

    @Test
    fun aBlankDefaultKeyRegistersNothing() {
        keys(defaultKey = "")

        assertTrue(knownSecrets.snapshot().isEmpty())
    }

    @Test
    fun aSavedKeyIsMaskedWithoutItsWhitespace() = runBlocking {
        keys().save(preset, "  $USER_KEY \n")

        assertMasked(USER_KEY)
    }

    @Test
    fun aKeyThatFailedToSaveIsStillMasked() = runBlocking {
        repository.failPuts = true

        runCatching { keys().save(preset, USER_KEY) }

        assertMasked(USER_KEY)
    }

    @Test
    fun aResolvedUserKeyIsMasked() = runBlocking {
        repository.keys[preset.code] = USER_KEY

        keys().resolve(preset)

        assertMasked(USER_KEY)
    }

    @Test
    fun aReplacedKeyStaysMasked() = runBlocking {
        val keys = keys()
        keys.save(preset, OLD_KEY)
        keys.save(preset, USER_KEY)
        keys.remove(preset)

        assertMasked(OLD_KEY)
        assertMasked(USER_KEY)
    }
}
