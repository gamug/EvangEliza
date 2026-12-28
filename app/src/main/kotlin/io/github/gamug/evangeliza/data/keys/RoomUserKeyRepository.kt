package io.github.gamug.evangeliza.data.keys

import io.github.gamug.evangeliza.data.db.SettingDao
import io.github.gamug.evangeliza.data.db.limitedQuery
import io.github.gamug.evangeliza.domain.Secret
import io.github.gamug.evangeliza.domain.SecretCipher
import io.github.gamug.evangeliza.domain.provider.UserKeyRepository

/**
 * Data layer: [UserKeyRepository] over the `setting` table. The ciphertext of a provider is the
 * row `ai.user_key.<provider code>`; no `SettingKey` names these rows, so the settings store never
 * reads them as a setting.
 */
internal class RoomUserKeyRepository(
    private val dao: SettingDao,
    private val cipher: SecretCipher
) : UserKeyRepository {
    override suspend fun get(providerCode: String): Secret? {
        val stored = limitedQuery { dao.value(rowName(providerCode)) } ?: return null
        return cipher.decrypt(stored, providerCode)
    }

    override suspend fun put(providerCode: String, key: Secret) {
        // Encrypt first, then one statement: a failure before it leaves the previous row alone.
        val stored = cipher.encrypt(key, providerCode)
        limitedQuery { dao.put(rowName(providerCode), stored) }
    }

    override suspend fun remove(providerCode: String) {
        limitedQuery { dao.delete(rowName(providerCode)) }
    }

    private fun rowName(providerCode: String) = "$ROW_PREFIX$providerCode"

    private companion object {
        const val ROW_PREFIX = "ai.user_key."
    }
}
