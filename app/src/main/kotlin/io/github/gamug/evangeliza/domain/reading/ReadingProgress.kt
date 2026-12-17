package io.github.gamug.evangeliza.domain.reading

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.warn
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val TAG = "ReadingProgress"

/** The most history entries kept (AC-FR005-02). */
const val HISTORY_LIMIT = 100

/**
 * Domain layer: the reading position and history (AC-FR005-01/02). A failed read or write never
 * stops reading: it is logged by its code only, never with a passage.
 */
class ReadingProgress(
    private val repository: ReadingProgressRepository,
    private val logger: AppLogger,
    private val now: () -> Long = System::currentTimeMillis
) {
    private val writes = Mutex()

    /** The saved position; null when there is none or it cannot be read. */
    suspend fun lastPosition(): ReadingPlace? = try {
        repository.lastPosition()
    } catch (e: DomainException) {
        logger.warn(TAG, "could not read the position", mapOf("code" to e.code.name), e)
        null
    }

    /** Saves [place] as the position and the newest history entry; a failure is only logged. */
    suspend fun record(place: ReadingPlace) {
        val visit = ReadingVisit(place, now())
        try {
            // A visit is always saved, even when the view model is cleared meanwhile.
            withContext(NonCancellable) {
                writes.withLock { repository.record(visit, HISTORY_LIMIT) }
            }
        } catch (e: DomainException) {
            logger.warn(TAG, "could not save the position", mapOf("code" to e.code.name), e)
        }
    }

    /** The history, newest first; a failure is thrown for the caller to show. */
    suspend fun history(): List<ReadingVisit> = repository.history(HISTORY_LIMIT)
}
