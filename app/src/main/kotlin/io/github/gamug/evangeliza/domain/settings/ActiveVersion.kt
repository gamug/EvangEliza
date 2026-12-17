package io.github.gamug.evangeliza.domain.settings

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.warn
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val TAG = "ActiveVersion"

/**
 * The Bible version the reader shows (AC-FR006-01/02). A choice is saved first and only then
 * becomes the active one, so the previous version stays active while the save runs.
 */
class ActiveVersion(private val settings: SettingsRepository, private val logger: AppLogger) {
    private val _selected = MutableStateFlow<String?>(null)

    /** The chosen version code; null until [load] has finished, and when none was ever chosen. */
    val selected: StateFlow<String?> = _selected.asStateFlow()

    private val _changes = MutableSharedFlow<String>(
        replay = 0,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    /** The codes saved by [select] since the process started. */
    val changes: SharedFlow<String> = _changes.asSharedFlow()

    private val writes = Mutex()
    private val reading = Mutex()
    private var loaded = false

    /** Reads the stored choice; it runs once, and a failed read gives no choice. */
    suspend fun load() = reading.withLock {
        if (loaded) return@withLock
        loaded = true
        try {
            _selected.compareAndSet(null, settings.get(SettingKeys.ReadingVersionKey))
        } catch (e: DomainException) {
            logger.warn(TAG, "could not read the version", mapOf("code" to e.code.name), e)
        }
    }

    /** The chosen version code, or null when none was chosen. */
    suspend fun current(): String? {
        load()
        return _selected.value
    }

    /** Saves [code] as the version to read; false when the save failed and the previous one stays. */
    suspend fun select(code: String): Boolean {
        load()
        return try {
            // A choice is always saved, even when the view model is cleared meanwhile.
            // The choice in memory follows the stored one in the same order, so two quick
            // choices never leave the memory with a different version than the stored one.
            withContext(NonCancellable) {
                writes.withLock {
                    settings.set(SettingKeys.ReadingVersionKey, code)
                    _selected.value = code
                    _changes.tryEmit(code)
                }
            }
            true
        } catch (e: DomainException) {
            logger.warn(
                TAG,
                "could not save the version",
                mapOf("code" to e.code.name, "version" to code),
                e
            )
            false
        }
    }
}
