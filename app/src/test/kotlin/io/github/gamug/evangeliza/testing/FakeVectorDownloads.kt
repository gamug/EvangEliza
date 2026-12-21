package io.github.gamug.evangeliza.testing

import io.github.gamug.evangeliza.domain.download.DownloadState
import io.github.gamug.evangeliza.domain.download.VectorDownloads
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Test helper: a state per version code that tests set with [emit], and a record of the calls. */
class FakeVectorDownloads : VectorDownloads {
    private val states = mutableMapOf<String, MutableStateFlow<DownloadState>>()

    val started = mutableListOf<String>()
    val paused = mutableListOf<String>()
    val cancelled = mutableListOf<String>()
    var startResult = true

    private fun flow(code: String) =
        states.getOrPut(code) { MutableStateFlow(DownloadState.NotDownloadable) }

    fun emit(code: String, state: DownloadState) {
        flow(code).value = state
    }

    override fun state(versionCode: String): StateFlow<DownloadState> = flow(versionCode)

    override fun start(versionCode: String): Boolean {
        started += versionCode
        return startResult
    }

    override fun pause(versionCode: String) {
        paused += versionCode
    }

    override fun cancel(versionCode: String) {
        cancelled += versionCode
    }

    override fun discard(versionCode: String) = Unit
}
