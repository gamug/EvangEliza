package io.github.gamug.evangeliza.data.provider

import io.github.gamug.evangeliza.domain.KnownSecrets
import io.github.gamug.evangeliza.domain.provider.AdapterKind
import io.github.gamug.evangeliza.domain.provider.ProviderKeys
import io.github.gamug.evangeliza.domain.provider.ProviderPresets
import io.github.gamug.evangeliza.testing.FakeUserKeyRepository
import io.github.gamug.evangeliza.testing.RecordingAppLogger
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

private const val USER_KEY = "fake-key-for-tests"
private const val DEFAULT_KEY = "fake-default-key-for-tests"

/** The key that [ProviderKeys] resolves is the one the provider sends in its header. */
class ProviderKeysRequestTest {
    private val keys =
        ProviderKeys(
            FakeUserKeyRepository(),
            DEFAULT_KEY,
            logger = RecordingAppLogger(),
            knownSecrets = KnownSecrets()
        )

    @Test
    fun theRequestHeaderCarriesTheUserKey() =
        eachPresetOf(AdapterKind.OPENAI_COMPATIBLE) { fixture ->
            runBlocking { keys.save(fixture.preset, USER_KEY) }
            fixture.enqueueFixture("success")

            fixture.ask(runBlocking { keys.resolve(fixture.preset) }.reveal())

            val sent = fixture.takeRequest()

            assertEquals(fixture.code, "Bearer $USER_KEY", sent.getHeader("Authorization"))
        }

    @Test
    fun withoutAUserKeyTheDefaultProviderSendsTheDefaultKey() {
        val preset = ProviderPresets.default
        val fixture = ProviderFixture(preset)
        try {
            fixture.enqueueFixture("success")

            fixture.ask(runBlocking { keys.resolve(preset) }.reveal())

            assertEquals("Bearer $DEFAULT_KEY", fixture.takeRequest().getHeader("Authorization"))
        } finally {
            fixture.stop()
        }
    }
}
