package io.github.gamug.evangeliza.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gamug.evangeliza.domain.AppLogger
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.error
import io.github.gamug.evangeliza.domain.reading.ReadingRepository
import io.github.gamug.evangeliza.domain.settings.ActiveVersion
import io.github.gamug.evangeliza.domain.versions.GetInstalledVersions
import io.github.gamug.evangeliza.domain.versions.SwitchResult
import io.github.gamug.evangeliza.domain.versions.SwitchVersion
import io.github.gamug.evangeliza.domain.versions.VersionRepository
import kotlin.time.TimeSource
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "VersionsViewModel"

// A switch that ends sooner than this shows no spinner.
private const val SPINNER_DELAY_MILLIS = 300L

/** The domain operations of S-18. */
class VersionsUseCases(
    reading: ReadingRepository,
    versions: VersionRepository,
    val active: ActiveVersion,
    val logger: AppLogger
) {
    val installed = GetInstalledVersions(versions)
    val switchVersion = SwitchVersion(reading, active, logger)
}

/** S-18: the stored versions, which one is read, and the switch to another one. */
class VersionsViewModel(
    private val useCases: VersionsUseCases,
    private val timing: SwitchTiming,
    private val timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic
) : ViewModel() {
    private val _state = MutableStateFlow(VersionsUiState())
    val state: StateFlow<VersionsUiState> = _state.asStateFlow()

    private val _notices = Channel<VersionNotice>(Channel.BUFFERED)

    /** One notice for each switch that ended. */
    val notices: Flow<VersionNotice> = _notices.receiveAsFlow()

    private var lastFailed: String? = null

    init {
        load()
    }

    /** Switches to [code]; the version being read and any tap during a switch are ignored. */
    fun select(code: String) {
        val current = _state.value
        if (code == current.activeCode || current.loadingCode != null) return
        switchTo(code)
    }

    /** Tries the switch that failed once more. */
    fun retry() {
        val code = lastFailed ?: return
        if (_state.value.loadingCode == null) switchTo(code)
    }

    /** Reads the list of versions again. */
    fun reload() = load()

    private fun load() {
        viewModelScope.launch {
            try {
                val versions = useCases.installed()
                val chosen = useCases.active.current()
                val active = versions.firstOrNull { it.info.code == chosen }
                    ?: versions.firstOrNull()
                _state.update {
                    it.copy(
                        versions = versions,
                        activeCode = active?.info?.code,
                        listFailed = false
                    )
                }
            } catch (e: DomainException) {
                useCases.logger.error(
                    TAG,
                    "could not list the versions",
                    mapOf("code" to e.code.name),
                    e
                )
                _state.update { it.copy(listFailed = true) }
            }
        }
    }

    private fun switchTo(code: String) {
        _state.update { it.copy(loadingCode = code, showSpinner = false) }
        viewModelScope.launch {
            val started = timeSource.markNow()
            val spinner = launch {
                delay(SPINNER_DELAY_MILLIS)
                _state.update { it.copy(showSpinner = true) }
            }
            val result = useCases.switchVersion(code)
            spinner.cancel()
            timing.report(code, started.elapsedNow())
            when (result) {
                is SwitchResult.Switched -> {
                    // A failure from before no longer matters; an old Reintentar does nothing.
                    lastFailed = null
                    _state.update {
                        it.copy(activeCode = code, loadingCode = null, showSpinner = false)
                    }
                    _notices.send(VersionNotice.Switched(result.version.name))
                }

                is SwitchResult.Failed -> {
                    lastFailed = code
                    _state.update { it.copy(loadingCode = null, showSpinner = false) }
                    _notices.send(VersionNotice.Failed)
                }
            }
        }
    }
}
