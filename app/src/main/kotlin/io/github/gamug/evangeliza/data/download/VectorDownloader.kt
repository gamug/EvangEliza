package io.github.gamug.evangeliza.data.download

import io.github.gamug.evangeliza.data.search.semantic.VerifiedCopy
import io.github.gamug.evangeliza.domain.download.FailureReason
import io.github.gamug.evangeliza.domain.download.InterruptReason
import java.io.File
import java.io.IOException
import kotlin.math.min
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

private const val MAX_ATTEMPTS = 4
private const val INITIAL_BACKOFF_MILLIS = 1_000L
private const val MAX_BACKOFF_MILLIS = 8_000L
private const val MAX_DOUBLINGS = 30
private const val STORAGE_HEADROOM_BYTES = 16L * 1024 * 1024

/** Data layer: how often and how slowly a failed request is repeated. [delay] is replaceable in tests. */
internal data class RetryPolicy(
    val maxAttempts: Int = MAX_ATTEMPTS,
    val initialBackoffMillis: Long = INITIAL_BACKOFF_MILLIS,
    val maxBackoffMillis: Long = MAX_BACKOFF_MILLIS,
    val delay: suspend (Long) -> Unit = { kotlinx.coroutines.delay(it) }
)

private class Tries(var failures: Int = 0)

/**
 * Data layer: downloads one index file with Range requests, resumes a partial file, checks the result (size,
 * SHA-256, adr-019 header and payload) and moves it into place in one step (FR-045).
 */
internal class VectorDownloader(
    private val source: RangeSource,
    private val layout: VectorFileLayout,
    private val freeSpace: (File) -> Long,
    private val retry: RetryPolicy = RetryPolicy()
) {
    /** [progress] gets the bytes on disk; [verifying] is called once the file is complete, before the checks. */
    suspend fun run(
        entry: VectorEntry,
        progress: (Long) -> Unit,
        verifying: () -> Unit
    ): RunOutcome {
        val part = layout.partFile(entry.versionCode)
        layout.dir.mkdirs()
        if (part.length() > entry.bytes) part.delete()
        return if (freeSpace(layout.dir) < entry.bytes - part.length() + STORAGE_HEADROOM_BYTES) {
            RunOutcome.Failed(FailureReason.STORAGE_FULL)
        } else {
            download(entry, part, progress, verifying)
        }
    }

    private suspend fun download(
        entry: VectorEntry,
        part: File,
        progress: (Long) -> Unit,
        verifying: () -> Unit
    ): RunOutcome {
        val tries = Tries()
        var outcome: RunOutcome? = null
        while (outcome == null) {
            outcome = nextOutcome(entry, part, tries, progress, verifying)
        }
        return outcome
    }

    // Null means: go round again.
    private suspend fun nextOutcome(
        entry: VectorEntry,
        part: File,
        tries: Tries,
        progress: (Long) -> Unit,
        verifying: () -> Unit
    ): RunOutcome? {
        if (part.length() == entry.bytes) return verifyAndMove(entry, part, verifying)
        val before = part.length()
        return when (val step = attemptOnce(entry, part, progress)) {
            Step.Continue -> null
            is Step.Stop -> step.outcome
            is Step.Retry -> onRetry(step.cause, tries, part, part.length() > before)
        }
    }

    private suspend fun attemptOnce(
        entry: VectorEntry,
        part: File,
        progress: (Long) -> Unit
    ): Step {
        val context = currentCoroutineContext()
        val offset = part.length()
        return try {
            val transfer = Transfer(entry, part, progress, context)
            source.fetch(entry.url, offset) { reply ->
                ReplyHandler.handle(reply, transfer, offset)
            }
        } catch (_: IOException) {
            // A cancelled call fails with an IOException; cancellation wins over a retry.
            context.ensureActive()
            if (freeSpace(layout.dir) < entry.bytes - part.length()) {
                Step.Stop(RunOutcome.Failed(FailureReason.STORAGE_FULL))
            } else {
                Step.Retry(RetryCause.CONNECTION)
            }
        }
    }

    private suspend fun onRetry(
        cause: RetryCause,
        tries: Tries,
        part: File,
        advanced: Boolean
    ): RunOutcome? {
        tries.failures = if (advanced) 1 else tries.failures + 1
        return when {
            tries.failures < retry.maxAttempts -> {
                retry.delay(backoffMillis(tries.failures))
                null
            }

            cause == RetryCause.CONNECTION -> RunOutcome.Interrupted(
                InterruptReason.CONNECTION_LOST
            )

            else -> {
                part.delete()
                RunOutcome.Failed(FailureReason.SERVER)
            }
        }
    }

    private fun backoffMillis(failures: Int): Long = min(
        retry.initialBackoffMillis shl (failures - 1).coerceIn(0, MAX_DOUBLINGS),
        retry.maxBackoffMillis
    )

    private fun verifyAndMove(entry: VectorEntry, part: File, verifying: () -> Unit): RunOutcome {
        verifying()
        return if (DownloadCheck.passes(part, entry)) {
            try {
                VerifiedCopy.move(part, layout.finalFile(entry.versionCode))
                RunOutcome.Installed
            } catch (_: IOException) {
                RunOutcome.Failed(FailureReason.UNKNOWN)
            }
        } else {
            part.delete()
            RunOutcome.Failed(FailureReason.CHECK_FAILED)
        }
    }
}
