package io.github.gamug.evangeliza.ui.reader

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.CheckPassage
import io.github.gamug.evangeliza.domain.reading.GetBooks
import io.github.gamug.evangeliza.domain.reading.GetChapter
import io.github.gamug.evangeliza.domain.reading.PassageAvailability
import io.github.gamug.evangeliza.domain.reading.ReadingPlace
import io.github.gamug.evangeliza.domain.reading.ReadingProgress
import io.github.gamug.evangeliza.domain.reading.ReadingRepository
import io.github.gamug.evangeliza.domain.reading.ResolveReadingVersion
import io.github.gamug.evangeliza.domain.reading.ResolveStartChapter
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import io.github.gamug.evangeliza.domain.settings.ActiveVersion
import io.github.gamug.evangeliza.domain.settings.TabsCardNotice
import io.github.gamug.evangeliza.ui.picker.NotAvailable
import io.github.gamug.evangeliza.ui.picker.PickerEntry
import kotlin.time.ComparableTimeMark
import kotlin.time.TimeSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val BOOK_KEY = "book"
private const val CHAPTER_KEY = "chapter"
private const val REQUEST_KEY = "request"

/** The domain operations of the reader. */
class ReaderUseCases(
    repository: ReadingRepository,
    val progress: ReadingProgress,
    val activeVersion: ActiveVersion
) {
    val resolveVersion = ResolveReadingVersion(repository, activeVersion)
    val getBooks = GetBooks(repository)
    val getChapter = GetChapter(repository)
    val checkPassage = CheckPassage(repository)
    val startChapter = ResolveStartChapter(repository, progress)

    /** The title of a chapter, such as "Génesis 1"; empty when the version has no such book. */
    suspend fun label(version: VersionInfo, ref: ChapterRef): String {
        val name = getBooks(version).firstOrNull { it.number == ref.book }?.name
        return name?.let { "$it ${ref.chapter}" }.orEmpty()
    }
}

/** Holds the reading position: the last chapter shown, which a failed load never changes. */
class ReaderViewModel(
    private val useCases: ReaderUseCases,
    private val timing: ReaderTiming,
    private val savedState: SavedStateHandle,
    private val tabsCard: TabsCardNotice,
    private val timeSource: TimeSource.WithComparableMarks = TimeSource.Monotonic
) : ViewModel() {
    private val _state = MutableStateFlow<ReaderUiState>(ReaderUiState.Loading(""))
    val state: StateFlow<ReaderUiState> = _state.asStateFlow()

    /** Whether the one-time S-03 card shows. */
    val tabsCardVisible: StateFlow<Boolean> = tabsCard.visible

    /** Closes the S-03 card for good; the only way to close it. */
    val dismissTabsCard: () -> Unit = { viewModelScope.launch { tabsCard.dismiss() } }

    private val pickerRequests = Channel<Unit>(Channel.CONFLATED)

    /** Emits when a requested passage is not available and the picker has to open. */
    val openPicker: Flow<Unit> = pickerRequests.receiveAsFlow()

    private var missingEntry: PickerEntry? = null

    /** What the picker opens on now; null until a chapter has been shown. */
    val pickerEntry: PickerEntry?
        get() = missingEntry ?: (_state.value as? ReaderUiState.Loaded)?.chapter?.let {
            PickerEntry(it.version, ChapterRef(it.book.number, it.number))
        }

    // One below the saved id: a restored chapter keeps its id, so the screen keeps its scroll.
    private var requestId = savedState.get<Long>(REQUEST_KEY)?.minus(1) ?: 0L
    private var request = Request(savedState.savedRef(), verse = null)
    private var undrawn: Undrawn? = null
    private var shown: ReadingPlace? = null
    private var job: Job? = null

    init {
        load()
        viewModelScope.launch { tabsCard.load() }
        viewModelScope.launch {
            useCases.activeVersion.changes.collect { code ->
                val from = shown
                if (from?.versionCode != code) {
                    missingEntry = null
                    val place = from ?: request.ref?.let { ReadingPlace(code, it, null) }
                    request = Request(null, null, keep = place)
                    load()
                }
            }
        }
    }

    fun open(ref: ChapterRef, verse: Int? = null) {
        request = Request(ref, verse)
        load()
    }

    /**
     * Opens a passage that may be missing from the version, as history, typed references and
     * citations will. A missing one opens the picker and leaves the position unchanged.
     */
    fun request(book: Int, chapter: Int, verse: Int?) {
        viewModelScope.launch {
            try {
                val version = useCases.resolveVersion()
                val found = useCases.checkPassage(version, book, chapter, verse)
                if (found is PassageAvailability.Available) {
                    open(found.ref, found.verse)
                } else {
                    val place = savedState.savedRef() ?: firstChapterOf(version)
                    val missing = NotAvailable(found, useCases.label(version, place))
                    missingEntry = PickerEntry(version, place, missing)
                    pickerRequests.send(Unit)
                }
            } catch (e: DomainException) {
                // The position is unchanged, so the error still names the chapter on screen.
                val shown = (_state.value as? ReaderUiState.Loaded)?.chapter
                _state.value = ReaderUiState.Error(
                    shown?.let { "${it.book.name} ${it.number}" }.orEmpty(),
                    e.code
                )
            }
        }
    }

    fun closePicker() {
        missingEntry = null
    }

    /** Loads the failed request again. */
    fun retry() = load()

    fun previous() {
        val chapter = (_state.value as? ReaderUiState.Loaded)?.chapter ?: return
        if (chapter.hasPrevious) open(ChapterRef(chapter.book.number, chapter.number - 1))
    }

    fun next() {
        val chapter = (_state.value as? ReaderUiState.Loaded)?.chapter ?: return
        if (chapter.hasNext) open(ChapterRef(chapter.book.number, chapter.number + 1))
    }

    fun onScrolledToVerse() {
        _state.update { (it as? ReaderUiState.Loaded)?.copy(scrollToVerse = null) ?: it }
    }

    /** Saves the chapter on screen again when the reader stops: a tab change, the picker or the background. */
    fun onLeave() {
        val place = shown ?: return
        viewModelScope.launch { useCases.progress.record(place) }
    }

    fun onChapterDrawn(drawnRequestId: Long) {
        val pending = undrawn?.takeIf { it.requestId == drawnRequestId } ?: return
        undrawn = null
        timing.report(pending.ref, pending.selected.elapsedNow())
    }

    private fun load() {
        val selected = timeSource.markNow()
        val id = ++requestId
        val wanted = request
        job?.cancel()
        _state.update {
            (it as? ReaderUiState.Loaded)?.copy(pending = true) ?: ReaderUiState.Loading("")
        }
        job = viewModelScope.launch {
            var label = ""
            try {
                val version = useCases.resolveVersion()
                // Without a saved state the reader opens where the last session stopped.
                val kept = wanted.keep?.let { useCases.startChapter.keep(version, it) }
                val ref = kept?.ref ?: wanted.ref ?: useCases.startChapter(version)
                val verse = if (kept != null) kept.verse else wanted.verse
                label = useCases.label(version, ref)
                _state.update {
                    if (it is ReaderUiState.Loading) ReaderUiState.Loading(label) else it
                }
                val chapter = useCases.getChapter(version, ref)
                savedState[BOOK_KEY] = ref.book
                savedState[CHAPTER_KEY] = ref.chapter
                savedState[REQUEST_KEY] = id
                undrawn = Undrawn(id, ref, selected)
                _state.value = ReaderUiState.Loaded(chapter, verse, id)
                val place = ReadingPlace(version.code, ref, verse)
                shown = place
                // Apart from `job`, so a quick next chapter does not cancel the save.
                viewModelScope.launch { useCases.progress.record(place) }
            } catch (e: DomainException) {
                _state.value = ReaderUiState.Error(label, e.code)
            }
        }
    }

    private class Request(val ref: ChapterRef?, val verse: Int?, val keep: ReadingPlace? = null)

    private class Undrawn(
        val requestId: Long,
        val ref: ChapterRef,
        val selected: ComparableTimeMark
    )
}

private fun firstChapterOf(version: VersionInfo) =
    ChapterRef(version.coverage.books.first, chapter = 1)

private fun SavedStateHandle.savedRef(): ChapterRef? {
    val book = get<Int>(BOOK_KEY)
    val chapter = get<Int>(CHAPTER_KEY)
    return if (book != null && chapter != null) ChapterRef(book, chapter) else null
}
