package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.error
import io.github.gamug.evangeliza.domain.warn
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val TAG = "Annotations"

/**
 * Domain layer: runs every annotation write. All use cases share one instance, so writes run one at
 * a time and what a write reads stays true until it is stored. A failure is logged and returned.
 * Log fields hold codes and counts only, never a text or a verse id.
 */
class AnnotationWrites(
    private val logger: AppLogger,
    private val now: () -> Long = System::currentTimeMillis
) {
    private val writes = Mutex()

    /** Runs [block] with the time of the write; it completes even if the caller is cancelled. */
    suspend fun <T> save(
        operation: String,
        fields: Map<String, Any?>,
        block: suspend (at: Long) -> T
    ): SaveResult<T> = try {
        val value = withContext(NonCancellable) { writes.withLock { block(now()) } }
        SaveResult.Saved(value)
    } catch (e: DomainException) {
        logger.error(
            TAG,
            "annotation write failed",
            mapOf("operation" to operation, "code" to e.code.name) + fields,
            e
        )
        SaveResult.SaveFailed(e.code)
    }

    /** The result of a write whose input is not valid; nothing is written. */
    fun rejected(operation: String): SaveResult.SaveFailed {
        logger.warn(
            TAG,
            "annotation write rejected",
            mapOf("operation" to operation, "code" to ErrorCode.VALIDATION.name)
        )
        return SaveResult.SaveFailed(ErrorCode.VALIDATION)
    }
}
