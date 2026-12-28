package io.github.gamug.evangeliza.domain

/**
 * Domain layer: turns a [Secret] into text that is safe to store, and back.
 *
 * [context] is bound to the stored text (the provider code), so a row moved to another context
 * does not decrypt. A failure is a [DomainException] with a fixed message that never holds the
 * secret: [encrypt] fails with STORAGE (the platform could not encrypt, so nothing is written);
 * [decrypt] fails with AUTHENTICATION for every reason the text cannot be read (a changed text, an
 * unknown format, another context, or a lost key), and it never creates a key.
 */
interface SecretCipher {
    suspend fun encrypt(plain: Secret, context: String): String

    suspend fun decrypt(stored: String, context: String): Secret
}
