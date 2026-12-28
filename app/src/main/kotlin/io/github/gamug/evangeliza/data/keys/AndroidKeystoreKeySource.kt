package io.github.gamug.evangeliza.data.keys

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

private const val PROVIDER = "AndroidKeyStore"
private const val KEY_BITS = 256

/**
 * Data layer: the one AES-256-GCM key in the Android Keystore, with no user authentication.
 * It is created on the first encryption, never on a decryption. The Keystore is touched only
 * when a key is asked for.
 */
internal class AndroidKeystoreKeySource(private val alias: String = ALIAS) :
    AesKeys by KeyGuard(lookup = { find(alias) }, create = { generate(alias) }) {
    companion object {
        const val ALIAS = "evangeliza.api_keys.v1"

        private fun keyStore(): KeyStore = KeyStore.getInstance(PROVIDER).apply { load(null) }

        private fun find(alias: String): SecretKey? = keyStore().getKey(alias, null) as? SecretKey

        private fun generate(alias: String): SecretKey {
            val spec = KeyGenParameterSpec.Builder(
                alias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(KEY_BITS)
                .build()
            return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER)
                .apply { init(spec) }
                .generateKey()
        }
    }
}
