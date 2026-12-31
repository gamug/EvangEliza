package io.github.gamug.evangeliza.ui.chats

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.settings.SettingKey
import io.github.gamug.evangeliza.domain.settings.SettingsRepository
import io.github.gamug.evangeliza.ui.reader.FakeSettingsRepository

/** Test helper: settings in memory whose writes fail with a storage error while [failWrites] is true. */
class FlakySettings : SettingsRepository {
    var failWrites = false
    private val memory = FakeSettingsRepository()

    override suspend fun <T> get(key: SettingKey<T>): T? = memory.get(key)

    override suspend fun <T> set(key: SettingKey<T>, value: T) {
        if (failWrites) throw DomainException(ErrorCode.STORAGE, "write failed")
        memory.set(key, value)
    }
}
