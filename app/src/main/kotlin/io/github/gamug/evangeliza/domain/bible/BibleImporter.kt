package io.github.gamug.evangeliza.domain.bible

import io.github.gamug.evangeliza.core.bible.BibleCsvFormatException
import io.github.gamug.evangeliza.core.text.TextNormalizer
import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.error
import io.github.gamug.evangeliza.domain.info
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.withTimeout

private const val TAG = "BibleImport"
private const val COPY_END = 80
private const val DONE = 100
private const val VERSION_TIMEOUT_MILLIS = 120_000L

/** Domain layer: a bundled version that still has to be imported. */
data class PendingVersion(val version: BundledVersion, val asset: BundledAsset)

/** Domain layer: what a run would do. [skipped] and [unavailable] hold version codes. */
data class ImportPlan(
    val pending: List<PendingVersion>,
    val skipped: List<String>,
    val unavailable: List<String>
)

/** What the current run is doing, so that a failure can be described. */
private class Run(val id: String, val startedAt: Long) {
    var versionCode: String? = null
    var percent = 0
}

/**
 * Domain layer: imports every bundled version that is not stored with the current normalization version. Each version
 * is one transaction. The run stops at the first failure. Logs never carry verse or license text.
 *
 * The stored SHA-256 is not compared with the manifest (adr-016): a text that changes without a new normalization
 * version is not imported again.
 */
class BibleImporter(
    private val source: BibleSource,
    private val store: BibleStore,
    private val logger: AppLogger,
    private val now: () -> Long = System::currentTimeMillis
) {
    suspend fun plan(): ImportPlan {
        val manifest = source.manifest()
        val states = store.versionStates()
        val (bundled, missing) = BundledVersions.all.partition { it.code in manifest }
        val (current, outdated) =
            bundled.partition { states[it.code] == TextNormalizer.NORMALIZATION_VERSION }
        return ImportPlan(
            pending = outdated.map { PendingVersion(it, manifest.getValue(it.code)) },
            skipped = current.map { it.code },
            unavailable = missing.map { it.code }
        )
    }

    /**
     * Runs the import and ends with [ImportProgress.Done] or [ImportProgress.Failed]. When nothing is pending, `Done`
     * is the only value. Collect it off the main thread: it reads files.
     */
    fun importAll(): Flow<ImportProgress> {
        val run = Run(UUID.randomUUID().toString(), now())
        // Room runs the transaction on its own dispatcher, so progress goes through a channel.
        return channelFlow { execute(run) }.catch { emit(failure(run, it)) }
    }

    private suspend fun ProducerScope<ImportProgress>.execute(run: Run) {
        val plan = plan()
        logger.info(
            TAG,
            "Import planned",
            mapOf(
                "runId" to run.id,
                "pending" to plan.pending.map { it.version.code },
                "skipped" to plan.skipped,
                "unavailable" to plan.unavailable
            )
        )
        if (plan.pending.isNotEmpty()) {
            copy(run, plan.pending)
            prepare(plan.pending)
        }
        send(
            ImportProgress.Done(
                plan.pending.map { it.version.code },
                plan.skipped,
                plan.unavailable
            )
        )
    }

    private suspend fun ProducerScope<ImportProgress>.copy(
        run: Run,
        pending: List<PendingVersion>
    ) {
        val total = pending.sumOf { it.asset.bytes }.coerceAtLeast(1L)
        var before = 0L
        send(ImportProgress.Copying(0))
        for ((version, asset) in pending) {
            run.versionCode = version.code
            val versionStart = now()
            val task = VersionImport(version, asset, source) { read ->
                val percent = (COPY_END * (before + read) / total).toInt().coerceAtMost(COPY_END)
                if (percent > run.percent) {
                    run.percent = percent
                    send(ImportProgress.Copying(percent))
                }
            }
            importVersion(version, task)
            before += asset.bytes
            logger.info(
                TAG,
                "Version imported",
                mapOf(
                    "runId" to run.id,
                    "version" to version.code,
                    "rows" to task.verseCount,
                    "bytes" to asset.bytes,
                    "elapsedMs" to now() - versionStart
                )
            )
        }
        run.versionCode = null
    }

    private suspend fun importVersion(version: BundledVersion, task: VersionImport) {
        // A timeout is a cancellation, which a flow would drop silently, so it becomes a failure here.
        try {
            withTimeout(VERSION_TIMEOUT_MILLIS) {
                store.replaceVersion(version.code) { task.writeTo(this, now()) }
            }
        } catch (e: TimeoutCancellationException) {
            throw DomainException(ErrorCode.TIMEOUT, "${version.code}: import timed out", e)
        }
    }

    private suspend fun ProducerScope<ImportProgress>.prepare(pending: List<PendingVersion>) {
        send(ImportProgress.Preparing(COPY_END))
        store.finalizeImport()
        val states = store.versionStates()
        if (pending.any { it.version.code !in states }) {
            throw DomainException(ErrorCode.DATA_DAMAGED, "an imported version is not stored")
        }
        send(ImportProgress.Preparing(DONE))
    }

    private fun failure(run: Run, error: Throwable): ImportProgress.Failed {
        val code = when (error) {
            is DomainException -> error.code
            is BibleCsvFormatException, is IOException -> ErrorCode.DATA_DAMAGED
            else -> ErrorCode.UNKNOWN
        }
        val fields = mutableMapOf<String, Any?>(
            "runId" to run.id,
            "version" to run.versionCode,
            "errorCode" to code.code,
            "elapsedMs" to now() - run.startedAt
        )
        if (error is BibleCsvFormatException) {
            fields["line"] = error.line
            fields["reason"] = error.reason
        }
        logger.error(TAG, "Import failed", fields, error)
        return ImportProgress.Failed(code, run.versionCode)
    }
}
