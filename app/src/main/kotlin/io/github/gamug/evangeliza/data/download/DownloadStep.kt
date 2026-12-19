package io.github.gamug.evangeliza.data.download

import io.github.gamug.evangeliza.domain.download.FailureReason
import io.github.gamug.evangeliza.domain.download.InterruptReason
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.ensureActive

private const val COPY_BUFFER_BYTES = 64 * 1024
private const val PROGRESS_STEP_BYTES = 256 * 1024L
private const val STATUS_OK = 200
private const val STATUS_PARTIAL = 206
private const val STATUS_REQUEST_TIMEOUT = 408
private const val STATUS_RANGE_NOT_SATISFIABLE = 416
private const val STATUS_TOO_MANY_REQUESTS = 429
private const val FIRST_SERVER_ERROR = 500
private const val LAST_SERVER_ERROR = 599
private val SERVER_ERRORS = FIRST_SERVER_ERROR..LAST_SERVER_ERROR

/** Data layer: how a run of [VectorDownloader] ends. */
internal sealed interface RunOutcome {
    data object Installed : RunOutcome

    data class Interrupted(val reason: InterruptReason) : RunOutcome

    data class Failed(val reason: FailureReason) : RunOutcome
}

/** Data layer: what to do after one request. */
internal sealed interface Step {
    /** Go on: the part grew, or was deleted to restart from zero. */
    data object Continue : Step

    data class Retry(val cause: RetryCause) : Step

    data class Stop(val outcome: RunOutcome) : Step
}

/** Why a request is tried again; it decides how a run ends when the attempts run out. */
internal enum class RetryCause { CONNECTION, SERVER }

private enum class BodyEnd { COMPLETE, SHORT, OVERFLOW }

/** Data layer: what one request writes to; [progress] gets the bytes on disk, [context] tells when to stop. */
internal class Transfer(
    val entry: VectorEntry,
    val part: File,
    val progress: (Long) -> Unit,
    val context: CoroutineContext
)

/** Data layer: turns one answer into a [Step] and writes its body into the part file. */
internal object ReplyHandler {
    fun handle(reply: RangeReply, transfer: Transfer, offset: Long): Step = when {
        reply.status == STATUS_PARTIAL && matches(reply.contentRange, offset, transfer.entry) ->
            write(reply.body, transfer, true)

        reply.status == STATUS_OK -> write(reply.body, transfer, false)

        reply.status == STATUS_PARTIAL || reply.status == STATUS_RANGE_NOT_SATISFIABLE ->
            restart(transfer.part, offset)

        reply.status == STATUS_REQUEST_TIMEOUT ||
            reply.status == STATUS_TOO_MANY_REQUESTS ||
            reply.status in SERVER_ERRORS -> Step.Retry(RetryCause.SERVER)

        else -> Step.Stop(RunOutcome.Failed(FailureReason.SERVER))
    }

    private fun matches(range: ContentRange?, offset: Long, entry: VectorEntry) =
        range != null && range.start == offset && range.total == entry.bytes

    // A server that cannot serve the range is asked again from zero; if that was already the request, give up.
    private fun restart(part: File, offset: Long): Step {
        part.delete()
        return if (offset > 0) Step.Continue else Step.Stop(RunOutcome.Failed(FailureReason.SERVER))
    }

    private fun write(body: InputStream, transfer: Transfer, append: Boolean): Step {
        val part = transfer.part
        val end = FileOutputStream(part, append).use { out ->
            copy(body, out, if (append) part.length() else 0L, transfer)
        }
        return when (end) {
            BodyEnd.COMPLETE -> Step.Continue

            BodyEnd.SHORT -> Step.Retry(RetryCause.SERVER)

            BodyEnd.OVERFLOW -> {
                part.delete()
                Step.Stop(RunOutcome.Failed(FailureReason.CHECK_FAILED))
            }
        }
    }

    private fun copy(
        body: InputStream,
        out: FileOutputStream,
        start: Long,
        transfer: Transfer
    ): BodyEnd {
        val limit = transfer.entry.bytes
        val buffer = ByteArray(COPY_BUFFER_BYTES)
        var total = start
        var reported = start
        var end: BodyEnd? = null
        while (end == null) {
            transfer.context.ensureActive()
            val read = body.read(buffer)
            when {
                read < 0 -> end = if (total == limit) BodyEnd.COMPLETE else BodyEnd.SHORT

                total + read > limit -> end = BodyEnd.OVERFLOW

                else -> {
                    out.write(buffer, 0, read)
                    total += read
                    if (total - reported >= PROGRESS_STEP_BYTES) {
                        transfer.progress(total)
                        reported = total
                    }
                }
            }
        }
        transfer.progress(total)
        return end
    }
}
