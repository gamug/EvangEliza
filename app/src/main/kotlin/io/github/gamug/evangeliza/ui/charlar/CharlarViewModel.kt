package io.github.gamug.evangeliza.ui.charlar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.charlar.DetallePhase
import io.github.gamug.evangeliza.domain.charlar.EffortAnswer
import io.github.gamug.evangeliza.domain.charlar.EffortRouting
import io.github.gamug.evangeliza.domain.download.VectorDownloads
import io.github.gamug.evangeliza.domain.reading.ResolveReadingVersion
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.domain.search.PassageTarget
import io.github.gamug.evangeliza.domain.settings.ActiveVersion
import io.github.gamug.evangeliza.domain.settings.AiNotice
import io.github.gamug.evangeliza.ui.navigation.CharlarArrival
import io.github.gamug.evangeliza.ui.navigation.PassageLink
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.TimeSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** The skeleton cards show when an answer takes longer than this (AC-FR015-01). */
private val SKELETON_DELAY = 300.milliseconds

/** How Buscar shows its wait: the skeleton cards after [skeletonDelay], and the optional [timing] report. */
class BuscarDisplay(val skeletonDelay: Duration = SKELETON_DELAY, val timing: BuscarTiming? = null)

/**
 * S-13 (FR-015, FR-049): the chat of the Charlar tab. A message goes to the router in the mode
 * chosen when it was sent; earlier messages never change, and a version change never re-runs them.
 */
class CharlarViewModel(
    private val router: EffortRouting,
    private val resolveVersion: ResolveReadingVersion,
    activeVersion: ActiveVersion,
    vectorDownloads: VectorDownloads,
    private val aiNotice: AiNotice,
    private val display: BuscarDisplay = BuscarDisplay()
) : ViewModel() {
    private val _state = MutableStateFlow(CharlarUiState())
    val state: StateFlow<CharlarUiState> = _state.asStateFlow()

    private val _events = Channel<CharlarEvent>(Channel.BUFFERED)
    val events: Flow<CharlarEvent> = _events.receiveAsFlow()

    private var nextId = 0
    private var currentCode: String? = null
    private var running: Job? = null

    /** The download card of the version being read (FR-045, FR-046). */
    internal val download = DownloadCardModel(vectorDownloads, viewModelScope)

    /** The sheet over the chat: the preview of a citation and the sheet of an answer. */
    internal val sheet = ChatSheetModel(_state)

    init {
        viewModelScope.launch {
            activeVersion.selected.collect {
                versionOrNull()?.let { version ->
                    currentCode = version.code
                    download.follow(version.code, version.name)
                    _state.update { it.copy(versionName = version.name) }
                }
            }
        }
        viewModelScope.launch {
            aiNotice.status.collect { status -> _state.update { it.copy(notice = status) } }
        }
        viewModelScope.launch { aiNotice.load() }
        viewModelScope.launch {
            download.card.collect { card -> _state.update { it.copy(download = card) } }
        }
        viewModelScope.launch {
            download.announcements.collect { announcement ->
                if (_state.value.mode != EffortMode.BUSCAR) {
                    _events.trySend(CharlarEvent.DownloadAnnounced(announcement))
                }
            }
        }
    }

    fun onDraftChange(text: String) = _state.update { it.copy(draft = text) }

    /** The mode of the next message; the row that is not available yet changes nothing. */
    fun selectMode(mode: EffortMode) {
        if (!mode.selectable) return
        _state.update { it.copy(mode = mode) }
        _events.trySend(CharlarEvent.ModeAnnounced(mode))
    }

    /** "Entendido": the notice is acknowledged for good. */
    fun acknowledgeNotice() {
        viewModelScope.launch { aiNotice.acknowledge() }
    }

    /**
     * Sends the field as a new message. Buscar keeps the text in the field; an AI mode clears it and counts an
     * arrival, and its first question acknowledges the notice. A field that [canSend] refuses does nothing.
     */
    fun submit() {
        val current = _state.value
        if (!current.canSend) return
        val text = current.draft.trim()
        download.dismiss()
        val query = ChatMessage.Query(nextId++, text, current.mode)
        val block = ChatMessage.Block(
            id = nextId++,
            queryId = query.id,
            versionCode = currentCode.orEmpty(),
            versionName = current.versionName,
            body = BlockBody.Searching(skeleton = false)
        )
        val ai = query.mode.usesAi
        _state.update {
            it.copy(
                messages = it.messages + query + block,
                busy = true,
                draft = if (ai) "" else it.draft,
                arrivals = if (ai) it.arrivals + 1 else it.arrivals
            )
        }
        if (ai) acknowledgeNotice()
        run(block.id, query.mode, text)
    }

    /** A tap on "Abrir capítulo"; the verse fades only when the card was searched in the version now read. */
    fun openPassage(id: VerseId, block: ChatMessage.Block) {
        _state.update { it.copy(sheet = null) }
        val target = PassageTarget(id.book, id.chapter, id.verse)
        val link = PassageLink(target, flash = block.versionCode == currentCode)
        _events.trySend(CharlarEvent.OpenPassage(link))
    }

    /**
     * "Usar el modo Buscar" and "Buscar sin conexión": the same text is searched in place of the banner, and the
     * field takes it only when the Reader has written nothing there.
     */
    fun useBuscar(blockId: Int) {
        val query = _state.value.queryToRerun(blockId) ?: return
        _state.update {
            it.copy(mode = EffortMode.BUSCAR)
                .withQueryMode(query.id, EffortMode.BUSCAR)
                .withDraftIfEmpty(query.text)
        }
        _events.trySend(CharlarEvent.ModeAnnounced(EffortMode.BUSCAR))
        run(blockId, EffortMode.BUSCAR, query.text)
    }

    /** "Reintentar": the same text is asked again in its mode; a search that could not run is repaired first. */
    fun retry(blockId: Int) {
        val query = _state.value.queryToRerun(blockId) ?: return
        val repair = _state.value.block(blockId)?.body is BlockBody.Unavailable
        run(blockId, query.mode, query.text, repair)
    }

    /** Another tab opens a new chat: nothing is run, only the field is filled. */
    fun arrive(arrival: CharlarArrival) {
        running?.cancel()
        _state.update {
            it.copy(
                mode = arrival.mode,
                draft = arrival.text,
                messages = emptyList(),
                busy = false,
                sheet = null,
                arrivals = it.arrivals + 1
            )
        }
        _events.trySend(CharlarEvent.FocusField)
    }

    private fun run(blockId: Int, mode: EffortMode, text: String, repair: Boolean = false) {
        running?.cancel()
        _state.update {
            it.withBody(blockId, BlockBody.Searching(skeleton = false)).copy(busy = true)
        }
        if (mode.usesAi) _events.trySend(CharlarEvent.AnswerAwaited)
        val started = TimeSource.Monotonic.markNow()
        running = viewModelScope.launch {
            // The skeleton is the wait of Buscar; an AI run shows its own phase line.
            val skeleton = if (mode.usesAi) {
                null
            } else {
                launch {
                    delay(display.skeletonDelay)
                    _state.update { it.withBody(blockId, BlockBody.Searching(skeleton = true)) }
                }
            }
            // The phases arrive off the main thread: they only update the state.
            val onPhase = { phase: DetallePhase ->
                _state.update {
                    if (isActive) it.withBody(blockId, BlockBody.Waiting(phase)) else it
                }
            }
            val answer = versionOrNull()?.let { version ->
                if (repair) {
                    onPhase(DetallePhase.EXPANDING)
                    router.repairSearch(version.code)
                }
                router.route(mode, text, version, onPhase)
            }
            skeleton?.cancel()
            answer?.passageLink()?.let { _events.trySend(CharlarEvent.OpenPassage(it)) }
            _state.update { it.answered(blockId, mode, answer) }
            if (answer is EffortAnswer.Detalle) _events.trySend(CharlarEvent.AnswerReady)
            display.timing?.report(started.elapsedNow())
        }
    }

    private suspend fun versionOrNull(): VersionInfo? = try {
        resolveVersion()
    } catch (_: DomainException) {
        null
    }
}
