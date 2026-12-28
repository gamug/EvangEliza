package io.github.gamug.evangeliza.data.keys

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.Secret
import io.github.gamug.evangeliza.domain.SecretCipher
import java.security.GeneralSecurityException
import java.security.ProviderException
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec

private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val VERSION_PREFIX = "1:"
private const val TAG_BITS = 128 // TAG_BYTES * 8
private const val TAG_BYTES = 16
private const val IV_BYTES = 12

/**
 * Data layer: AES-256-GCM with a new IV for each encryption and the context as associated data.
 * The stored text is `1:` and the Base64 of the IV followed by the ciphertext and its tag; `1` is
 * the format version.
 */
internal class AesGcmSecretCipher(private val keys: AesKeys) : SecretCipher {
    override suspend fun encrypt(plain: Secret, context: String): String = try {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, keys.forEncryption())
        cipher.updateAAD(context.encodeToByteArray())
        val sealed = cipher.doFinal(plain.reveal().encodeToByteArray())
        VERSION_PREFIX + Base64.getEncoder().encodeToString(cipher.iv + sealed)
    } catch (e: GeneralSecurityException) {
        throw cannotEncrypt(e)
    } catch (e: ProviderException) {
        throw cannotEncrypt(e)
    }

    override suspend fun decrypt(stored: String, context: String): Secret = try {
        require(stored.startsWith(VERSION_PREFIX)) { "unknown format" }
        val bytes = Base64.getDecoder().decode(stored.removePrefix(VERSION_PREFIX))
        require(bytes.size > IV_BYTES + TAG_BYTES) { "too short" }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            keys.existing(),
            GCMParameterSpec(TAG_BITS, bytes, 0, IV_BYTES)
        )
        cipher.updateAAD(context.encodeToByteArray())
        Secret(cipher.doFinal(bytes, IV_BYTES, bytes.size - IV_BYTES).decodeToString())
    } catch (e: GeneralSecurityException) {
        throw unreadable(e)
    } catch (e: ProviderException) {
        throw unreadable(e)
    } catch (e: IllegalArgumentException) {
        throw unreadable(e)
    }

    private fun cannotEncrypt(cause: Exception) =
        DomainException(ErrorCode.STORAGE, "The provider key could not be encrypted", cause)

    private fun unreadable(cause: Exception) =
        DomainException(ErrorCode.AUTHENTICATION, "The saved provider key cannot be read", cause)
}
