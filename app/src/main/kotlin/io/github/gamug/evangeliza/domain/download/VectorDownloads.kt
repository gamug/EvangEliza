package io.github.gamug.evangeliza.domain.download

import kotlinx.coroutines.flow.StateFlow

/** Domain layer: downloads the search index of a Bible version that is not bundled (FR-045). */
interface VectorDownloads {
    /** The state of [versionCode]; it never ends and always has a value. */
    fun state(versionCode: String): StateFlow<DownloadState>

    /**
     * Starts the download, or resumes it from the partial file when the state is Paused or Interrupted; from Failed
     * or Idle it starts from zero. Returns false when the version is not downloadable, is installed, or any
     * download is already running.
     */
    fun start(versionCode: String): Boolean

    /** Stops a running download and keeps the partial file (state Paused). Does nothing unless Downloading. */
    fun pause(versionCode: String)

    /** Stops the download, deletes the partial file and returns to Idle. */
    fun cancel(versionCode: String)

    /** Deletes an installed file that later failed its load check; the state becomes Failed(CHECK_FAILED). */
    fun discard(versionCode: String)
}
