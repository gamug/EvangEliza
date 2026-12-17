package io.github.gamug.evangeliza.data.settings

import io.github.gamug.evangeliza.data.db.EvangelizaDatabase
import io.github.gamug.evangeliza.data.db.limitedQuery
import io.github.gamug.evangeliza.domain.settings.SettingKey
import io.github.gamug.evangeliza.domain.settings.SettingsRepository

/** Data layer: [SettingsRepository] over the `setting` table. */
class RoomSettingsRepository(database: EvangelizaDatabase) : SettingsRepository {
    private val dao = database.settingDao()

    override suspend fun <T> get(key: SettingKey<T>): T? = limitedQuery {
        dao.value(key.name)?.let(key.decode)
    }

    override suspend fun <T> set(key: SettingKey<T>, value: T) = limitedQuery {
        dao.put(key.name, key.encode(value))
    }
}
