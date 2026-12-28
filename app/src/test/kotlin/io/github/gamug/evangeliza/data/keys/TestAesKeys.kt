package io.github.gamug.evangeliza.data.keys

import java.security.GeneralSecurityException
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

private const val KEY_BITS = 256

/** Test helper: an ordinary AES key in memory, so the real cipher code runs on the JVM. */
internal class TestAesKeys(var key: SecretKey? = newAesKey()) : AesKeys {
    var created = 0
        private set

    override fun forEncryption(): SecretKey = key ?: newAesKey().also {
        key = it
        created++
    }

    override fun existing(): SecretKey = key ?: throw GeneralSecurityException("no key")
}

internal fun newAesKey(): SecretKey =
    KeyGenerator.getInstance("AES").apply { init(KEY_BITS) }.generateKey()
