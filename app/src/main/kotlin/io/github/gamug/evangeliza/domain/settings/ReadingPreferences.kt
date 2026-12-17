package io.github.gamug.evangeliza.domain.settings

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.warn
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val TAG = "ReadingPreferences"

/**
 * How the reading looks (AC-FR004-01/02). The style is kept in memory, so a setter shows its
 * change at once; when the write fails the change is undone and the setter says so.
 */
class ReadingPreferences(private val settings: SettingsRepository, private val logger: AppLogger) {
    private val _style = MutableStateFlow<ReadingStyle?>(null)

    /** The style; null until [load] has finished. */
    val style: StateFlow<ReadingStyle?> = _style.asStateFlow()

    private val writes = Mutex()
    private val reading = Mutex()
    private var loaded = false

    /** Reads the stored style; it runs once, and a failed read gives the default style. */
    suspend fun load() = reading.withLock {
        if (loaded) return@withLock
        loaded = true
        try {
            val stored = ReadingStyle(
                theme = settings.get(SettingKeys.ReadingThemeKey) ?: ReadingTheme.LIGHT,
                fontStep = settings.get(SettingKeys.ReadingFontSizeKey) ?: ReadingFontStep.Default,
                lineSpacing = settings.get(SettingKeys.ReadingLineSpacingKey)
                    ?: ReadingLineSpacing.NORMAL
            )
            // A setter that ran during the read has the newer value for its field.
            _style.compareAndSet(null, stored)
        } catch (e: DomainException) {
            _style.compareAndSet(null, ReadingStyle.Default)
            logger.warn(TAG, "could not read the reading style", mapOf("code" to e.code.name), e)
        }
    }

    /** Returns false when the choice could not be saved; the previous one is then back. */
    suspend fun setTheme(theme: ReadingTheme): Boolean = change(
        key = SettingKeys.ReadingThemeKey,
        value = theme,
        read = { it.theme },
        apply = { style, value -> style.copy(theme = value) }
    )

    suspend fun setFontStep(step: ReadingFontStep): Boolean = change(
        key = SettingKeys.ReadingFontSizeKey,
        value = step,
        read = { it.fontStep },
        apply = { style, value -> style.copy(fontStep = value) }
    )

    suspend fun setLineSpacing(spacing: ReadingLineSpacing): Boolean = change(
        key = SettingKeys.ReadingLineSpacingKey,
        value = spacing,
        read = { it.lineSpacing },
        apply = { style, value -> style.copy(lineSpacing = value) }
    )

    private suspend fun <T> change(
        key: SettingKey<T>,
        value: T,
        read: (ReadingStyle) -> T,
        apply: (ReadingStyle, T) -> ReadingStyle
    ): Boolean {
        load()
        val previous = (_style.value ?: ReadingStyle.Default).let(read)
        _style.update { apply(it ?: ReadingStyle.Default, value) }
        return try {
            // A tap is always saved, even when the view model is cleared meanwhile.
            withContext(NonCancellable) { writes.withLock { settings.set(key, value) } }
            true
        } catch (e: DomainException) {
            // Undo only while the field still holds this call's value, not a newer choice.
            _style.update { current ->
                if (current != null && read(current) == value) apply(current, previous) else current
            }
            logger.warn(TAG, "could not save the reading style", mapOf("code" to e.code.name), e)
            false
        }
    }
}
