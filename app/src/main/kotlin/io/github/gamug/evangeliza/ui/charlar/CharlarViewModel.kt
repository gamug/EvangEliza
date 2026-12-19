package io.github.gamug.evangeliza.ui.charlar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.download.VectorDownloads
import io.github.gamug.evangeliza.domain.reading.ResolveReadingVersion
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import io.github.gamug.evangeliza.domain.search.BuscarItem
import io.github.gamug.evangeliza.domain.search.EffortMode
import io.github.gamug.evangeliza.domain.search.EffortRouting
import io.github.gamug.evangeliza.domain.search.PassageTarget
import io.github.gamug.evangeliza.domain.settings.ActiveVersion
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
import kotlinx.coroutines.launch

/** The skeleton cards show when an answer takes longer than this (AC-FR015-01). */
private val SKELETON_DELAY = 300.milliseconds

/**
 * S-13 (FR-015, FR-049): the chat of the Charlar tab. A message goes to the router in the mode
 * chosen when it was sent; earlier messages never change, and a version change never re-runs them.
 */
class CharlarViewModel(
    private val router: EffortRouting,
    private val resolveVersion: ResolveReadingVersion,
    activeVersion: ActiveVersion,
    vectorDownloads: VectorDownloads,
    private val skeletonDelay: Duration = SKELETON_DELAY,
    private val timing: BuscarTiming? = null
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

    /** Sends the field as a new message; the text stays in the field. A blank field or a busy chat does nothing. */
    fun submit() {
        val current = _state.value
        val text = current.draft.trim()
        if (text.isEmpty() || current.busy) return
        download.dismiss()
        val query = ChatMessage.Query(nextId++, text, current.mode)
        val block = ChatMessage.Block(
            id = nextId++,
            queryId = query.id,
            versionCode = currentCode.orEmpty(),
            versionName = current.versionName,
            body = BlockBody.Searching(skeleton = false)
        )
        _state.update { it.copy(messages = it.messages + query + block, busy = true) }
        run(block.id, query.mode, text)
    }

    /** A tap on "Abrir capítulo"; the verse fades only when the card was searched in the version now read. */
    fun openPassage(item: BuscarItem, block: ChatMessage.Block) {
        val target = PassageTarget(item.id.book, item.id.chapter, item.id.verse)
        val link = PassageLink(target, flash = block.versionCode == currentCode)
        _events.trySend(CharlarEvent.OpenPassage(link))
    }

    /** "Usar el modo Buscar": the same text is searched in place of the banner. */
    fun useBuscar(blockId: Int) {
        val query = _state.value.queryToRerun(blockId) ?: return
        _state.update {
            it.copy(mode = EffortMode.BUSCAR).withQueryMode(query.id, EffortMode.BUSCAR)
        }
        _events.trySend(CharlarEvent.ModeAnnounced(EffortMode.BUSCAR))
        run(blockId, EffortMode.BUSCAR, query.text)
    }

    /** "Reintentar": the same text is asked again in the mode it was sent in. */
    fun retry(blockId: Int) {
        val query = _state.value.queryToRerun(blockId) ?: return
        run(blockId, query.mode, query.text)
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
                arrivals = it.arrivals + 1
            )
        }
        _events.trySend(CharlarEvent.FocusField)
    }

    private fun run(blockId: Int, mode: EffortMode, text: String) {
        _state.update {
            it.withBody(blockId, BlockBody.Searching(skeleton = false)).copy(busy = true)
        }
        val started = TimeSource.Monotonic.markNow()
        running = viewModelScope.launch {
            val skeleton = launch {
                delay(skeletonDelay)
                _state.update { it.withBody(blockId, BlockBody.Searching(skeleton = true)) }
            }
            val answer = versionOrNull()?.let { router.route(mode, text, it) }
            skeleton.cancel()
            answer?.passageLink()?.let { _events.trySend(CharlarEvent.OpenPassage(it)) }
            _state.update { it.answered(blockId, answer) }
            timing?.report(started.elapsedNow())
        }
    }

    private suspend fun versionOrNull(): VersionInfo? = try {
        resolveVersion()
    } catch (_: DomainException) {
        null
    }
}
