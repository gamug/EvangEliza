package io.github.gamug.evangeliza.ui.reader

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.reading.ReadingProgress
import io.github.gamug.evangeliza.domain.settings.ActiveVersion
import io.github.gamug.evangeliza.domain.settings.ReadingPreferences
import io.github.gamug.evangeliza.domain.settings.SettingKey
import io.github.gamug.evangeliza.domain.settings.SettingsRepository
import io.github.gamug.evangeliza.domain.settings.TabsCardNotice

/** Test helper: an in-memory settings store. */
class FakeSettingsRepository : SettingsRepository {
    private val stored = mutableMapOf<String, String>()

    override suspend fun <T> get(key: SettingKey<T>): T? = stored[key.name]?.let(key.decode)

    override suspend fun <T> set(key: SettingKey<T>, value: T) {
        stored[key.name] = key.encode(value)
    }
}

/** Test helper: a logger that logs nothing. */
fun quietLogger(): AppLogger = object : AppLogger {
    override fun log(
        level: LogLevel,
        tag: String,
        message: String,
        fields: Map<String, Any?>,
        error: Throwable?
    ) = Unit
}

/** Test helper: a tabs card notice over memory that logs nothing. */
fun quietTabsCard() = TabsCardNotice(FakeSettingsRepository(), quietLogger())

/** Test helper: the active version over memory that logs nothing. */
fun quietActiveVersion() = ActiveVersion(FakeSettingsRepository(), quietLogger())

/** Test helper: reading preferences over memory that log nothing. */
fun quietReadingPreferences() = ReadingPreferences(FakeSettingsRepository(), quietLogger())

/** Test helper: reading progress over memory that logs nothing. */
fun quietReadingProgress(
    repository: FakeReadingProgressRepository = FakeReadingProgressRepository()
) = ReadingProgress(repository, quietLogger())
