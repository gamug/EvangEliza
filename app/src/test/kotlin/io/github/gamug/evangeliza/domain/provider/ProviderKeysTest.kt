package io.github.gamug.evangeliza.domain.provider

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.KnownSecrets
import io.github.gamug.evangeliza.domain.Secret
import io.github.gamug.evangeliza.testing.FakeUserKeyRepository
import io.github.gamug.evangeliza.testing.RecordingAppLogger
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

private const val USER_KEY = "fake-key-for-tests"
private const val DEFAULT_KEY = "fake-default-key-for-tests"
private const val OTHER_KEY = "fake-other-key-for-tests"

class ProviderKeysTest {
    private val repository = FakeUserKeyRepository()
    private val logger = RecordingAppLogger()
    private val deepseek = ProviderPresets.byCode("deepseek")!!
    private val openai = ProviderPresets.byCode("openai")!!

    private fun keys(defaultKey: String = DEFAULT_KEY) = ProviderKeys(
        repository,
        defaultKey,
        ProviderPresets.default.code,
        logger,
        KnownSecrets()
    )

    private fun resolve(preset: ProviderPreset, keys: ProviderKeys = keys()): String =
        runBlocking { keys.resolve(preset).reveal() }

    private fun codeOfResolveFailure(preset: ProviderPreset, keys: ProviderKeys = keys()) =
        assertThrows(DomainException::class.java) { runBlocking { keys.resolve(preset) } }.code

    @Test
    fun theDefaultProviderIsTheOneOfThePresetsByDefault() {
        val keys =
            ProviderKeys(repository, DEFAULT_KEY, logger = logger, knownSecrets = KnownSecrets())

        assertEquals(DEFAULT_KEY, resolve(deepseek, keys))
    }

    @Test
    fun theUserKeyBeatsTheDefault() = runBlocking {
        val keys = keys()
        keys.save(deepseek, USER_KEY)

        assertEquals(USER_KEY, resolve(deepseek, keys))
        assertEquals(KeySource.USER, keys.source(deepseek))
    }

    @Test
    fun theDefaultKeyServesOnlyTheDefaultProvider() = runBlocking {
        val keys = keys()

        assertEquals(DEFAULT_KEY, resolve(deepseek, keys))
        assertEquals(KeySource.INCLUDED, keys.source(deepseek))
        assertEquals(ErrorCode.AUTHENTICATION, codeOfResolveFailure(openai, keys))
        assertEquals(KeySource.MISSING, keys.source(openai))
    }

    @Test
    fun noKeyGivesAuthentication() = runBlocking {
        val keys = keys(defaultKey = "")

        assertEquals(ErrorCode.AUTHENTICATION, codeOfResolveFailure(deepseek, keys))
        assertEquals(KeySource.MISSING, keys.source(deepseek))
    }

    @Test
    fun aBlankDefaultKeyCountsAsNone() = runBlocking {
        val keys = keys(defaultKey = "  ")

        assertEquals(ErrorCode.AUTHENTICATION, codeOfResolveFailure(deepseek, keys))
        assertEquals(KeySource.MISSING, keys.source(deepseek))
    }

    @Test
    fun saveTrimsTheKey() = runBlocking {
        keys().save(deepseek, "  $USER_KEY \n")

        assertEquals(USER_KEY, repository.keys["deepseek"])
    }

    @Test
    fun aBlankSaveReturnsToTheDefault() = runBlocking {
        val keys = keys()
        keys.save(deepseek, USER_KEY)

        keys.save(deepseek, "   ")

        assertEquals(DEFAULT_KEY, resolve(deepseek, keys))
        assertEquals(KeySource.INCLUDED, keys.source(deepseek))
    }

    @Test
    fun removeReturnsToTheDefault() = runBlocking {
        val keys = keys()
        keys.save(deepseek, USER_KEY)

        keys.remove(deepseek)

        assertEquals(DEFAULT_KEY, resolve(deepseek, keys))
    }

    @Test
    fun eachProviderHasItsOwnKey() = runBlocking {
        val keys = keys()
        keys.save(deepseek, USER_KEY)
        keys.save(openai, OTHER_KEY)

        assertEquals(USER_KEY, resolve(deepseek, keys))
        assertEquals(OTHER_KEY, resolve(openai, keys))

        keys.remove(openai)

        assertEquals(USER_KEY, resolve(deepseek, keys))
        assertEquals(KeySource.MISSING, keys.source(openai))
    }

    @Test
    fun anUnreadableKeyIsKeptAndNeverReplacedByTheDefault() = runBlocking {
        repository.keys["deepseek"] = "damaged"
        repository.unreadable.add("deepseek")
        val keys = keys()

        assertEquals(KeySource.UNREADABLE, keys.source(deepseek))
        assertEquals(ErrorCode.AUTHENTICATION, codeOfResolveFailure(deepseek, keys))
        assertEquals("damaged", repository.keys["deepseek"])
    }

    @Test
    fun theReaderEntersTheKeyAgainAfterAnUnreadableOne() = runBlocking {
        repository.keys["deepseek"] = "damaged"
        repository.unreadable.add("deepseek")
        val keys = keys()
        assertEquals(KeySource.UNREADABLE, keys.source(deepseek))

        keys.save(deepseek, USER_KEY)

        assertEquals(KeySource.USER, keys.source(deepseek))
        assertEquals(USER_KEY, resolve(deepseek, keys))
    }

    @Test
    fun anUnreadableKeyIsLoggedWithCodesOnly() = runBlocking {
        repository.keys["deepseek"] = "damaged"
        repository.unreadable.add("deepseek")

        keys().source(deepseek)

        val call = logger.calls.single()
        assertEquals("authentication", call.fields["code"])
        assertEquals("deepseek", call.fields["provider"])
        assertFalse("damaged" in call.toString())
    }

    @Test
    fun aFailedSaveIsStorageAndKeepsThePreviousKey() = runBlocking {
        val keys = keys()
        keys.save(deepseek, USER_KEY)
        repository.failPuts = true

        val error = assertThrows(DomainException::class.java) {
            runBlocking { keys.save(deepseek, OTHER_KEY) }
        }

        assertEquals(ErrorCode.STORAGE, error.code)
        assertEquals(USER_KEY, resolve(deepseek, keys))
    }

    @Test
    fun aStorageFailureWhileReadingIsNotTakenForAnUnreadableKey() = runBlocking {
        val failing = object : UserKeyRepository {
            override suspend fun get(providerCode: String) =
                throw DomainException(ErrorCode.STORAGE, "database failed")

            override suspend fun put(providerCode: String, key: Secret) = Unit

            override suspend fun remove(providerCode: String) = Unit
        }
        val keys =
            ProviderKeys(failing, DEFAULT_KEY, logger = logger, knownSecrets = KnownSecrets())

        val error = assertThrows(DomainException::class.java) {
            runBlocking { keys.source(deepseek) }
        }

        assertEquals(ErrorCode.STORAGE, error.code)
    }
}
