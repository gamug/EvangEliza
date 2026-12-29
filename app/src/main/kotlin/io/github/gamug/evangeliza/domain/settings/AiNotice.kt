package io.github.gamug.evangeliza.domain.settings

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.warn
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val TAG = "AiNotice"

/** UNKNOWN until the store was read: no question may be sent then, and no card shows. */
enum class AiNoticeStatus { UNKNOWN, PENDING, SEEN }

/**
 * The one-time notice "Antes de preguntar" (FR-014, AC-FR014-03), kept in memory for the
 * session.
 */
class AiNotice(private val settings: SettingsRepository, private val logger: AppLogger) {
    private val _status = MutableStateFlow(AiNoticeStatus.UNKNOWN)
    val status: StateFlow<AiNoticeStatus> = _status.asStateFlow()
    private val reading = Mutex()

    /**
     * Reads the store once; when it returns the status is known. A failed read shows the
     * notice.
     */
    suspend fun load() {
        reading.withLock {
            if (_status.value == AiNoticeStatus.UNKNOWN) {
                // An acknowledgement made during the read wins.
                _status.compareAndSet(AiNoticeStatus.UNKNOWN, read())
            }
        }
    }

    /** Entendido, or the first AI question; a failed write still counts as seen for the session. */
    suspend fun acknowledge() {
        if (_status.getAndUpdate { AiNoticeStatus.SEEN } == AiNoticeStatus.SEEN) return
        try {
            // A tap is always saved, even when the view model is cleared meanwhile.
            withContext(NonCancellable) {
                settings.set(SettingKeys.AiNoticeKey, AiNoticeRecord.SEEN)
            }
        } catch (e: DomainException) {
            logger.warn(TAG, "could not save the notice state", mapOf("code" to e.code.name), e)
        }
    }

    private suspend fun read(): AiNoticeStatus = try {
        when (settings.get(SettingKeys.AiNoticeKey)) {
            AiNoticeRecord.SEEN -> AiNoticeStatus.SEEN
            null -> AiNoticeStatus.PENDING
        }
    } catch (e: DomainException) {
        logger.warn(TAG, "could not read the notice state", mapOf("code" to e.code.name), e)
        AiNoticeStatus.PENDING
    }
}
