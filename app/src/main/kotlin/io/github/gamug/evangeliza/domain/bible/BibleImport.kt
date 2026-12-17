package io.github.gamug.evangeliza.domain.bible

import io.github.gamug.evangeliza.domain.ErrorCode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Domain layer: what the first run has to show. */
sealed interface FirstRunState {
    data object Checking : FirstRunState

    data object NotNeeded : FirstRunState

    data class Running(val progress: ImportProgress) : FirstRunState

    data class Failed(val code: ErrorCode) : FirstRunState

    data object Done : FirstRunState
}

/** Domain layer: the first-launch import as the rest of the app sees it. */
interface BibleImport {
    val state: StateFlow<FirstRunState>

    /** Starts a run. It does nothing while a run is going or after one has succeeded. */
    fun start()

    /** The bounded manual retry after a failure. */
    fun retry()
}

/** Domain layer: runs [importer] in [scope], which must use a background dispatcher and outlive the screens. */
class DefaultBibleImport(private val importer: BibleImporter, private val scope: CoroutineScope) :
    BibleImport {
    private val mutableState = MutableStateFlow<FirstRunState>(FirstRunState.Checking)
    private var job: Job? = null

    override val state: StateFlow<FirstRunState> = mutableState.asStateFlow()

    @Synchronized
    override fun start() {
        val current = mutableState.value
        val succeeded = current == FirstRunState.Done || current == FirstRunState.NotNeeded
        // A failed run can still be finishing when the user retries, so its state is what counts.
        val running = job?.isActive == true && current !is FirstRunState.Failed
        if (succeeded || running) return
        mutableState.value = FirstRunState.Checking
        job = scope.launch { importer.importAll().collect { mutableState.value = stateOf(it) } }
    }

    override fun retry() = start()

    private fun stateOf(progress: ImportProgress): FirstRunState = when (progress) {
        is ImportProgress.Failed -> FirstRunState.Failed(progress.code)

        is ImportProgress.Done ->
            if (progress.imported.isEmpty()) FirstRunState.NotNeeded else FirstRunState.Done

        is ImportProgress.Copying, is ImportProgress.Preparing -> FirstRunState.Running(progress)
    }
}
