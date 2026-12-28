package io.github.gamug.evangeliza.data.keys

import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.Secret
import java.security.KeyStore
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

private const val TEST_ALIAS = "evangeliza.api_keys.test"
private const val KEY = "fake-key-for-tests"
private const val PROVIDER = "deepseek"

/**
 * The Keystore round trip on a device. It uses its own alias, never the one of the app, and
 * deletes it before and after. Run it only on the read-only emulator on port 5580.
 */
@RunWith(AndroidJUnit4::class)
class AndroidKeystoreKeySourceTest {
    private val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }

    @Before
    @After
    fun deleteTheTestKey() {
        keyStore.deleteEntry(TEST_ALIAS)
    }

    private fun cipher() = AesGcmSecretCipher(AndroidKeystoreKeySource(TEST_ALIAS))

    @Test
    fun aKeyRoundTripsThroughTheKeystore() = runBlocking {
        val stored = cipher().encrypt(Secret(KEY), PROVIDER)

        assertFalse(KEY in stored)
        assertEquals(KEY, cipher().decrypt(stored, PROVIDER).reveal())
    }

    @Test
    fun anotherProvidersContextFails() = runBlocking {
        val stored = cipher().encrypt(Secret(KEY), PROVIDER)

        val error = assertThrows(DomainException::class.java) {
            runBlocking { cipher().decrypt(stored, "openai") }
        }

        assertEquals(ErrorCode.AUTHENTICATION, error.code)
    }

    @Test
    fun decryptingWithoutTheKeystoreKeyFailsAndCreatesNone() = runBlocking {
        val stored = cipher().encrypt(Secret(KEY), PROVIDER)
        keyStore.deleteEntry(TEST_ALIAS)

        val error = assertThrows(DomainException::class.java) {
            runBlocking { cipher().decrypt(stored, PROVIDER) }
        }

        assertEquals(ErrorCode.AUTHENTICATION, error.code)
        assertFalse(keyStore.containsAlias(TEST_ALIAS))
    }
}
