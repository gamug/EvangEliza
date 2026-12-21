package io.github.gamug.evangeliza.domain.download

/** Domain layer: where the download of one Bible version's search index stands (FR-045). */
sealed interface DownloadState {
    /** The version has no downloadable index: it is bundled or unknown. */
    data object NotDownloadable : DownloadState

    /** Nothing downloaded yet; [totalBytes] is the size of the file. */
    data class Idle(val totalBytes: Long) : DownloadState

    data class Downloading(val bytesDone: Long, val totalBytes: Long) : DownloadState

    /** The user paused; the part already downloaded is kept. */
    data class Paused(val bytesDone: Long, val totalBytes: Long) : DownloadState

    /** The download stopped by itself and can resume from [bytesDone]. */
    data class Interrupted(val reason: InterruptReason, val bytesDone: Long, val totalBytes: Long) :
        DownloadState

    /** The file is complete and is being checked. */
    data object Verifying : DownloadState

    data class Failed(val reason: FailureReason) : DownloadState

    /** The index file is in place and verified. */
    data object Installed : DownloadState
}

/** Why a download stopped without the user asking. */
enum class InterruptReason { CONNECTION_LOST, APP_CLOSED }

/** Why a download failed for good. */
enum class FailureReason { SERVER, STORAGE_FULL, CHECK_FAILED, UNKNOWN }
