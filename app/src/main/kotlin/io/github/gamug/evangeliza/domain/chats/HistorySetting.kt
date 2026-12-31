package io.github.gamug.evangeliza.domain.chats

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.settings.SettingKeys
import io.github.gamug.evangeliza.domain.settings.SettingsRepository
import io.github.gamug.evangeliza.domain.warn
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val TAG = "HistorySetting"

/** UNKNOWN until the row was read; while it is UNKNOWN nothing is saved. */
enum class HistoryState { UNKNOWN, ON, OFF }

/**
 * Domain layer: the switch "Guardar historial" (FR-035). No row means on. A failed read leaves it
 * UNKNOWN, so nothing is saved until a read or a change works; a failed change goes back to the
 * previous value. Logs hold codes only.
 */
class HistorySetting(private val settings: SettingsRepository, private val logger: AppLogger) {
    private val _state = MutableStateFlow(HistoryState.UNKNOWN)
    val state: StateFlow<HistoryState> = _state.asStateFlow()
    private val access = Mutex()

    /** The value now; a known one is kept in memory, an UNKNOWN one reads the store again. */
    suspend fun current(): HistoryState = access.withLock {
        if (_state.value == HistoryState.UNKNOWN) {
            _state.value = read()
        }
        _state.value
    }

    /** True when the new value was stored; false when it failed and the previous one stays. */
    suspend fun change(on: Boolean): Boolean = access.withLock {
        try {
            // A tap is always stored, even when its caller goes away meanwhile.
            withContext(NonCancellable) { settings.set(SettingKeys.SaveHistoryKey, on) }
            _state.value = on.toState()
            true
        } catch (e: DomainException) {
            logger.warn(TAG, "could not store the switch", mapOf("code" to e.code.name), e)
            false
        }
    }

    private suspend fun read(): HistoryState = try {
        settings.get(SettingKeys.SaveHistoryKey)?.toState() ?: HistoryState.ON
    } catch (e: DomainException) {
        logger.warn(TAG, "could not read the switch", mapOf("code" to e.code.name), e)
        HistoryState.UNKNOWN
    }

    private fun Boolean.toState() = if (this) HistoryState.ON else HistoryState.OFF
}
