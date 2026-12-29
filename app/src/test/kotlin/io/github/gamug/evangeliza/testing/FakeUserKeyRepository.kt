package io.github.gamug.evangeliza.testing

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.Secret
import io.github.gamug.evangeliza.domain.provider.UserKeyRepository

/** Test helper: keys in memory; a provider code in [unreadable] fails like a damaged row. */
class FakeUserKeyRepository : UserKeyRepository {
    val keys = mutableMapOf<String, String>()
    val unreadable = mutableSetOf<String>()
    var failPuts = false
    var failRemoves = false
    var getFailure: ErrorCode? = null

    override suspend fun get(providerCode: String): Secret? {
        getFailure?.let { throw DomainException(it, "keystore failed") }
        if (providerCode in unreadable) {
            throw DomainException(ErrorCode.AUTHENTICATION, "The saved key cannot be read")
        }
        return keys[providerCode]?.let(::Secret)
    }

    override suspend fun put(providerCode: String, key: Secret) {
        if (failPuts) throw DomainException(ErrorCode.STORAGE, "keystore failed")
        unreadable.remove(providerCode)
        keys[providerCode] = key.reveal()
    }

    override suspend fun remove(providerCode: String) {
        if (failRemoves) throw DomainException(ErrorCode.STORAGE, "keystore failed")
        unreadable.remove(providerCode)
        keys.remove(providerCode)
    }
}
