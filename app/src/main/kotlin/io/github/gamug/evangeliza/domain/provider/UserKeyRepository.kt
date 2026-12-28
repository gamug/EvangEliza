package io.github.gamug.evangeliza.domain.provider

import io.github.gamug.evangeliza.domain.Secret

/** Domain layer: the Reader's own API key of each provider, stored encrypted (FR-024). */
interface UserKeyRepository {
    /**
     * The saved key of [providerCode], or null when there is none.
     *
     * A saved key that cannot be read fails with a DomainException coded AUTHENTICATION; the row
     * is not touched.
     */
    suspend fun get(providerCode: String): Secret?

    /** Replaces the key of [providerCode]; a failure (STORAGE) keeps the previous key. */
    suspend fun put(providerCode: String, key: Secret)

    suspend fun remove(providerCode: String)
}
