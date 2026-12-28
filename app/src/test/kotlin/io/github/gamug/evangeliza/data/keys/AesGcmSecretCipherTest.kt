package io.github.gamug.evangeliza.data.keys

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.Secret
import java.security.GeneralSecurityException
import java.security.ProviderException
import java.util.Base64
import javax.crypto.SecretKey
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val KEY = "fake-key-for-tests"
private const val PROVIDER = "deepseek"
private const val PREFIX = "1:"
private const val IV_BYTES = 12
private const val TAG_BYTES = 16

class AesGcmSecretCipherTest {
    private val keys = TestAesKeys()
    private val cipher = AesGcmSecretCipher(keys)

    private fun encrypt(context: String = PROVIDER) =
        runBlocking { cipher.encrypt(Secret(KEY), context) }

    private fun failure(block: suspend () -> Unit): DomainException {
        val error = runCatching { runBlocking { block() } }.exceptionOrNull()
        assertTrue("expected a DomainException but got $error", error is DomainException)
        return error as DomainException
    }

    private fun assertUnreadable(stored: String, context: String = PROVIDER) {
        val error = failure { cipher.decrypt(stored, context) }
        assertEquals(ErrorCode.AUTHENTICATION, error.code)
        assertFalse(KEY in error.stackTraceToString())
    }

    private fun tampered(stored: String, change: (ByteArray) -> ByteArray): String {
        val bytes = Base64.getDecoder().decode(stored.removePrefix(PREFIX))
        return PREFIX + Base64.getEncoder().encodeToString(change(bytes))
    }

    private fun flip(value: Byte): Byte = (value + 1).toByte()

    @Test
    fun aKeyRoundTrips() {
        val stored = encrypt()

        assertEquals(KEY, runBlocking { cipher.decrypt(stored, PROVIDER) }.reveal())
    }

    @Test
    fun aNewCipherWithTheSameKeyReadsTheRow() {
        val stored = encrypt()

        val other = AesGcmSecretCipher(TestAesKeys(keys.key))

        assertEquals(KEY, runBlocking { other.decrypt(stored, PROVIDER) }.reveal())
    }

    @Test
    fun twoEncryptionsOfTheSameKeyDiffer() {
        assertNotEquals(encrypt(), encrypt())
    }

    @Test
    fun theStoredTextHasTheVersionAndHoldsNoKey() {
        val stored = encrypt()

        assertTrue(stored.startsWith(PREFIX))
        assertFalse(KEY in stored)
        val bytes = Base64.getDecoder().decode(stored.removePrefix(PREFIX))
        assertFalse(KEY in String(bytes, Charsets.ISO_8859_1))
    }

    @Test
    fun aChangedCiphertextFails() {
        val stored = encrypt()

        assertUnreadable(tampered(stored) { it.also { b -> b[b.size / 2] = flip(b[b.size / 2]) } })
    }

    @Test
    fun aChangedIvFails() {
        val stored = encrypt()

        assertUnreadable(tampered(stored) { it.also { b -> b[0] = flip(b[0]) } })
    }

    @Test
    fun aTruncatedTagFails() {
        assertUnreadable(tampered(encrypt()) { it.copyOf(it.size - 1) })
    }

    @Test
    fun anotherProvidersContextFails() {
        assertUnreadable(encrypt("openai"), PROVIDER)
    }

    @Test
    fun anUnknownVersionFails() {
        assertUnreadable("2:" + encrypt().removePrefix(PREFIX))
        assertUnreadable(encrypt().removePrefix(PREFIX))
        assertUnreadable("")
    }

    @Test
    fun malformedBase64Fails() {
        assertUnreadable("1:not base64 !!")
        assertUnreadable("1:")
    }

    @Test
    fun aShortInputFails() {
        assertUnreadable(PREFIX + Base64.getEncoder().encodeToString(ByteArray(5)))
    }

    @Test
    fun anotherKeyFails() {
        val stored = encrypt()

        val other = AesGcmSecretCipher(TestAesKeys(newAesKey()))
        val error = failure { other.decrypt(stored, PROVIDER) }

        assertEquals(ErrorCode.AUTHENTICATION, error.code)
    }

    @Test
    fun aRuntimeKeystoreFailureIsStorageWhenEncrypting() {
        val broken =
            object : AesKeys {
                override fun forEncryption(): SecretKey = throw ProviderException("keystore died")

                override fun existing(): SecretKey = throw ProviderException("keystore died")
            }

        val error = failure { AesGcmSecretCipher(broken).encrypt(Secret(KEY), PROVIDER) }

        assertEquals(ErrorCode.STORAGE, error.code)
        assertFalse(KEY in error.stackTraceToString())
    }

    @Test
    fun aRuntimeKeystoreFailureIsUnreadableWhenDecrypting() {
        val stored = encrypt()
        val broken =
            object : AesKeys {
                override fun forEncryption(): SecretKey = throw ProviderException("keystore died")

                override fun existing(): SecretKey = throw ProviderException("keystore died")
            }

        val error = failure { AesGcmSecretCipher(broken).decrypt(stored, PROVIDER) }

        assertEquals(ErrorCode.AUTHENTICATION, error.code)
    }

    @Test
    fun theStoredTextHoldsAnIvAndTheCiphertextWithItsTag() {
        val bytes = Base64.getDecoder().decode(encrypt().removePrefix(PREFIX))

        assertEquals(IV_BYTES + KEY.length + TAG_BYTES, bytes.size)
    }

    @Test
    fun decryptWithoutAKeyFailsAndCreatesNone() {
        val stored = encrypt()
        val empty = TestAesKeys(key = null)

        val error = failure { AesGcmSecretCipher(empty).decrypt(stored, PROVIDER) }

        assertEquals(ErrorCode.AUTHENTICATION, error.code)
        assertNull(empty.key)
        assertEquals(0, empty.created)
    }

    @Test
    fun anEncryptionFailureIsStorage() {
        val broken = object : AesKeys {
            override fun forEncryption(): SecretKey = throw GeneralSecurityException("keystore")

            override fun existing(): SecretKey = throw GeneralSecurityException("keystore")
        }

        val error = failure { AesGcmSecretCipher(broken).encrypt(Secret(KEY), PROVIDER) }

        assertEquals(ErrorCode.STORAGE, error.code)
        assertFalse(KEY in error.stackTraceToString())
    }
}
