package io.github.gamug.evangeliza.data.keys

import java.security.GeneralSecurityException
import javax.crypto.SecretKey

/** Data layer: where the AES key of the cipher comes from. */
internal interface AesKeys {
    /** The key to encrypt with; it is created when there is none. */
    fun forEncryption(): SecretKey

    /** The key to decrypt with; it fails with [GeneralSecurityException] and never creates one. */
    fun existing(): SecretKey
}

/** Data layer: finds the key with [lookup] and creates it with [create], one caller at a time. */
internal class KeyGuard(private val lookup: () -> SecretKey?, private val create: () -> SecretKey) :
    AesKeys {
    override fun forEncryption(): SecretKey = synchronized(LOCK) { lookup() ?: create() }

    override fun existing(): SecretKey = synchronized(LOCK) { lookup() }
        ?: throw GeneralSecurityException("The key is missing")

    private companion object {
        // One lock for the process, so two guards over the same alias cannot replace each other.
        val LOCK = Any()
    }
}
