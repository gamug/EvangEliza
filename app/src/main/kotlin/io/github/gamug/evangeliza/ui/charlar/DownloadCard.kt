package io.github.gamug.evangeliza.ui.charlar

import androidx.annotation.StringRes
import io.github.gamug.evangeliza.R
import io.github.gamug.evangeliza.domain.download.DownloadState
import io.github.gamug.evangeliza.domain.download.FailureReason
import io.github.gamug.evangeliza.domain.download.InterruptReason

private const val QUARTER = 25
private const val LAST_QUARTER = 3

/** What the download card of S-13 shows (FR-045, FR-046). */
sealed interface DownloadCard {
    val versionName: String

    data class Offer(override val versionName: String, val totalBytes: Long) : DownloadCard

    data class Downloading(
        override val versionName: String,
        val bytesDone: Long,
        val totalBytes: Long
    ) : DownloadCard

    data class Paused(override val versionName: String, val bytesDone: Long, val totalBytes: Long) :
        DownloadCard

    data class Verifying(override val versionName: String) : DownloadCard

    data class Done(override val versionName: String) : DownloadCard

    data class Problem(override val versionName: String, val problem: DownloadProblem) :
        DownloadCard
}

/** Why a download card reports a problem; [resumable] problems offer "Reanudar", the others "Reintentar". */
enum class DownloadProblem(
    @StringRes val title: Int,
    @StringRes val reason: Int,
    val resumable: Boolean
) {
    CONNECTION_LOST(
        R.string.charlar_download_interrupted_title,
        R.string.charlar_download_reason_connection,
        resumable = true
    ),
    APP_CLOSED(
        R.string.charlar_download_interrupted_title,
        R.string.charlar_download_reason_app_closed,
        resumable = true
    ),
    SERVER(
        R.string.charlar_download_failed_title,
        R.string.charlar_download_reason_server,
        resumable = false
    ),
    STORAGE_FULL(
        R.string.charlar_download_failed_title,
        R.string.charlar_download_reason_storage,
        resumable = false
    ),
    UNKNOWN(
        R.string.charlar_download_failed_title,
        R.string.charlar_download_reason_unknown,
        resumable = false
    ),
    CHECK_FAILED(
        R.string.charlar_download_invalid_title,
        R.string.charlar_download_reason_invalid,
        resumable = false
    )
}

/** What is read aloud, politely, when the download card changes. */
sealed interface DownloadAnnouncement {
    data object Started : DownloadAnnouncement

    data class Percent(val value: Int) : DownloadAnnouncement

    data object Paused : DownloadAnnouncement

    data object Verifying : DownloadAnnouncement

    data object Done : DownloadAnnouncement

    data class Problem(val problem: DownloadProblem) : DownloadAnnouncement
}

/** The card for this state; [previous] is the card now shown, which tells a finished download from an installed one. */
internal fun DownloadState.toCard(versionName: String, previous: DownloadCard?): DownloadCard? =
    when (this) {
        DownloadState.NotDownloadable -> null
        is DownloadState.Idle -> DownloadCard.Offer(versionName, totalBytes)
        is DownloadState.Downloading -> DownloadCard.Downloading(versionName, bytesDone, totalBytes)
        is DownloadState.Paused -> DownloadCard.Paused(versionName, bytesDone, totalBytes)
        is DownloadState.Interrupted -> DownloadCard.Problem(versionName, reason.toProblem())
        DownloadState.Verifying -> DownloadCard.Verifying(versionName)
        is DownloadState.Failed -> DownloadCard.Problem(versionName, reason.toProblem())
        DownloadState.Installed -> previous?.let { DownloadCard.Done(versionName) }
    }

private fun InterruptReason.toProblem(): DownloadProblem = when (this) {
    InterruptReason.CONNECTION_LOST -> DownloadProblem.CONNECTION_LOST
    InterruptReason.APP_CLOSED -> DownloadProblem.APP_CLOSED
}

private fun FailureReason.toProblem(): DownloadProblem = when (this) {
    FailureReason.SERVER -> DownloadProblem.SERVER
    FailureReason.STORAGE_FULL -> DownloadProblem.STORAGE_FULL
    FailureReason.CHECK_FAILED -> DownloadProblem.CHECK_FAILED
    FailureReason.UNKNOWN -> DownloadProblem.UNKNOWN
}

/**
 * What to read aloud when the card goes from [previous] to [next]; nothing when a card first appears, so opening the
 * screen is silent. The progress is read at 25, 50 and 75 %, never at every step.
 */
internal fun announcementFor(previous: DownloadCard?, next: DownloadCard?): DownloadAnnouncement? {
    if (previous == null || next == null) return null
    return when (next) {
        is DownloadCard.Offer -> null

        is DownloadCard.Downloading -> downloadingAnnouncement(previous, next)

        is DownloadCard.Paused -> DownloadAnnouncement.Paused.takeIf {
            previous !is DownloadCard.Paused
        }

        is DownloadCard.Verifying -> DownloadAnnouncement.Verifying.takeIf {
            previous !is DownloadCard.Verifying
        }

        is DownloadCard.Done -> DownloadAnnouncement.Done.takeIf { previous !is DownloadCard.Done }

        is DownloadCard.Problem -> DownloadAnnouncement.Problem(next.problem).takeIf {
            next !=
                previous
        }
    }
}

private fun downloadingAnnouncement(
    previous: DownloadCard,
    next: DownloadCard.Downloading
): DownloadAnnouncement? {
    if (previous !is DownloadCard.Downloading) return DownloadAnnouncement.Started
    val quarter = next.quarter()
    return DownloadAnnouncement.Percent(quarter * QUARTER).takeIf { quarter > previous.quarter() }
}

private fun DownloadCard.Downloading.quarter(): Int =
    (percent(bytesDone, totalBytes) / QUARTER).coerceAtMost(LAST_QUARTER)
