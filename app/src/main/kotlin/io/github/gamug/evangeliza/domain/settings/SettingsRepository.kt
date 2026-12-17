package io.github.gamug.evangeliza.domain.settings

/** A typed key of the settings store; [decode] gives null for a stored value it does not know. */
class SettingKey<T>(val name: String, val encode: (T) -> String, val decode: (String) -> T?)

/** Domain layer: small persistent settings. Failures are thrown as DomainException. */
interface SettingsRepository {
    /** The stored value, or null when the key is absent or its value cannot be decoded. */
    suspend fun <T> get(key: SettingKey<T>): T?

    suspend fun <T> set(key: SettingKey<T>, value: T)
}
