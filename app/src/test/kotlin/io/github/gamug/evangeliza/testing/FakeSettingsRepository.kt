package io.github.gamug.evangeliza.testing

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.settings.SettingKey
import io.github.gamug.evangeliza.domain.settings.SettingsRepository

/** Test helper: an in-memory settings store whose reads and writes can be made to fail. */
class FakeSettingsRepository : SettingsRepository {
    val stored = mutableMapOf<String, String>()
    var failReads = false
    var readFailure = ErrorCode.STORAGE
    var failWrites = false
    var reads = 0
    var writes = 0

    override suspend fun <T> get(key: SettingKey<T>): T? {
        reads++
        if (failReads) throw DomainException(readFailure, "read failed")
        return stored[key.name]?.let(key.decode)
    }

    override suspend fun <T> set(key: SettingKey<T>, value: T) {
        writes++
        if (failWrites) throw DomainException(ErrorCode.STORAGE, "write failed")
        stored[key.name] = key.encode(value)
    }
}
