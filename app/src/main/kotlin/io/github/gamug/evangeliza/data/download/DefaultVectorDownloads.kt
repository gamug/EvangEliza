package io.github.gamug.evangeliza.data.download

import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.download.DownloadState
import io.github.gamug.evangeliza.domain.download.FailureReason
import io.github.gamug.evangeliza.domain.download.InterruptReason
import io.github.gamug.evangeliza.domain.download.VectorDownloads
import io.github.gamug.evangeliza.domain.info
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private const val TAG = "VectorDownloads"

private enum class Stop { PAUSE, CANCEL }

private class ActiveRun(val code: String) {
    lateinit var job: Job
    var stop = Stop.PAUSE
}

/** Data layer: one download at a time, its state per version, and the files behind them (FR-045). */
internal class DefaultVectorDownloads(
    private val entries: Map<String, VectorEntry>,
    private val downloader: VectorDownloader,
    private val layout: VectorFileLayout,
    private val scope: CoroutineScope,
    private val logger: AppLogger
) : VectorDownloads {
    private val lock = Any()
    private val states = HashMap<String, MutableStateFlow<DownloadState>>()
    private var active: ActiveRun? = null

    override fun state(versionCode: String): StateFlow<DownloadState> = flow(versionCode)

    override fun start(versionCode: String): Boolean = synchronized(lock) {
        val entry = entries[versionCode]
        val current = flow(versionCode).value
        val installed = current is DownloadState.Installed && layout.finalFile(versionCode).isFile
        if (entry == null || installed || active != null) {
            false
        } else {
            if (current is DownloadState.Failed || current is DownloadState.Idle) {
                layout.partFile(versionCode).delete()
            }
            launchRun(entry)
            true
        }
    }

    override fun pause(versionCode: String) {
        synchronized(lock) {
            val run = active?.takeIf { it.code == versionCode }
            if (run != null && flow(versionCode).value is DownloadState.Downloading) {
                run.stop = Stop.PAUSE
                run.job.cancel()
            }
        }
    }

    override fun cancel(versionCode: String) {
        synchronized(lock) {
            val entry = entries[versionCode]
            val run = active?.takeIf { it.code == versionCode }
            if (run != null) {
                run.stop = Stop.CANCEL
                run.job.cancel()
            } else if (entry != null && flow(versionCode).value !is DownloadState.Installed) {
                layout.partFile(versionCode).delete()
                flow(versionCode).value = DownloadState.Idle(entry.bytes)
            }
        }
    }

    override fun discard(versionCode: String) {
        synchronized(lock) {
            if (entries.containsKey(versionCode)) {
                layout.finalFile(versionCode).delete()
                flow(versionCode).value = DownloadState.Failed(FailureReason.CHECK_FAILED)
            }
        }
    }

    private fun flow(code: String): MutableStateFlow<DownloadState> = synchronized(lock) {
        states.getOrPut(code) { MutableStateFlow(initialState(code)) }
    }

    private fun initialState(code: String): DownloadState {
        val entry = entries[code] ?: return DownloadState.NotDownloadable
        val partial = layout.partFile(code).length()
        return when {
            layout.finalFile(code).isFile -> DownloadState.Installed

            partial > 0 -> DownloadState.Interrupted(
                InterruptReason.APP_CLOSED,
                partial,
                entry.bytes
            )

            else -> DownloadState.Idle(entry.bytes)
        }
    }

    // Called with the lock held, so the coroutine cannot settle before [ActiveRun.job] is set.
    private fun launchRun(entry: VectorEntry) {
        val code = entry.versionCode
        val flow = flow(code)
        flow.value = DownloadState.Downloading(layout.partFile(code).length(), entry.bytes)
        val run = ActiveRun(code)
        active = run
        run.job = scope.launch {
            val outcome = try {
                downloader.run(
                    entry,
                    { done -> flow.value = DownloadState.Downloading(done, entry.bytes) },
                    { flow.value = DownloadState.Verifying }
                )
            } catch (_: IOException) {
                RunOutcome.Failed(FailureReason.UNKNOWN)
            }
            settle(run, entry, outcome)
        }
        // Also runs for a job that was cancelled before it started, so the state cannot stay Downloading.
        run.job.invokeOnCompletion { cause ->
            if (cause is CancellationException) settleStopped(run, entry)
        }
    }

    private fun settle(run: ActiveRun, entry: VectorEntry, outcome: RunOutcome) {
        val partial = layout.partFile(entry.versionCode).length()
        val next = when (outcome) {
            RunOutcome.Installed -> DownloadState.Installed

            is RunOutcome.Interrupted -> DownloadState.Interrupted(
                outcome.reason,
                partial,
                entry.bytes
            )

            is RunOutcome.Failed -> DownloadState.Failed(outcome.reason)
        }
        logger.info(
            TAG,
            "vector download",
            mapOf(
                "version" to entry.versionCode,
                "outcome" to outcome::class.simpleName
            )
        )
        synchronized(lock) {
            flow(entry.versionCode).value = next
            if (active === run) active = null
        }
    }

    private fun settleStopped(run: ActiveRun, entry: VectorEntry) {
        val code = entry.versionCode
        val settled = synchronized(lock) {
            val part = layout.partFile(code)
            val owner = active === run
            if (owner) {
                flow(code).value = if (run.stop == Stop.CANCEL) {
                    part.delete()
                    DownloadState.Idle(entry.bytes)
                } else {
                    DownloadState.Paused(part.length(), entry.bytes)
                }
                active = null
            }
            owner
        }
        if (settled) {
            logger.info(
                TAG,
                "vector download",
                mapOf(
                    "version" to code,
                    "outcome" to run.stop.name
                )
            )
        }
    }
}
