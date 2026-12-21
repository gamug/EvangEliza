package io.github.gamug.evangeliza.ui.picker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.bible.Coverage
import io.github.gamug.evangeliza.domain.reading.BookInfo
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.GetBooks
import io.github.gamug.evangeliza.domain.reading.GetChapterCount
import io.github.gamug.evangeliza.domain.reading.GetVerseCount
import io.github.gamug.evangeliza.domain.reading.PassageAvailability
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Holds the steps of one opening of the picker (S-04) and its S-05 message. */
class PickerViewModel(
    private val getBooks: GetBooks,
    private val getChapterCount: GetChapterCount,
    private val getVerseCount: GetVerseCount,
    private val entry: PickerEntry
) : ViewModel() {
    private val _state = MutableStateFlow(
        PickerUiState(
            versionName = entry.version.name,
            currentBook = entry.current.book,
            ntOnlyNote = entry.version.coverage == Coverage.NEW_TESTAMENT,
            banner = bannerOf(entry)
        )
    )
    val state: StateFlow<PickerUiState> = _state.asStateFlow()
    private var job: Job? = null

    init {
        load()
    }

    /** Loads the books again. */
    fun retry() = load()

    fun selectBook(book: BookInfo) = startOnly {
        val count = getChapterCount(entry.version, book.number) ?: book.chapterCount
        _state.update {
            it.copy(step = PickerStep.Chapters(book), chapterCount = count, banner = null)
        }
    }

    fun selectChapter(chapter: Int) {
        val book = (_state.value.step as? PickerStep.Chapters)?.book ?: return
        startOnly {
            val count = getVerseCount(entry.version, ChapterRef(book.number, chapter))
            _state.update {
                it.copy(step = PickerStep.Verses(book, chapter, count), banner = null)
            }
        }
    }

    /** The passage for [verse], or for the whole chapter when it is null. */
    fun choose(verse: Int?): PickerChoice? = (_state.value.step as? PickerStep.Verses)?.let {
        PickerChoice(ChapterRef(it.book.number, it.chapter), verse)
    }

    fun back(): PickerBack {
        val current = _state.value
        if (current.closes) return PickerBack.Close
        job?.cancel()
        val previous = when (val step = current.step) {
            is PickerStep.Verses -> PickerStep.Chapters(step.book)
            else -> PickerStep.Books
        }
        _state.update { it.copy(step = previous) }
        return PickerBack.Moved
    }

    private fun load() {
        _state.update { it.copy(loading = true, errorCode = null) }
        startOnly {
            val books = getBooks(entry.version)
            _state.update {
                // While its message shows, a missing chapter opens on the chapters of its book.
                val requested = entry.notAvailable?.availability.takeIf { _ -> it.banner != null }
                val missing = requested as? PassageAvailability.ChapterMissing
                it.copy(
                    books = books,
                    step = missing?.let { found -> PickerStep.Chapters(found.book) }
                        ?: PickerStep.Books,
                    chapterCount = missing?.book?.chapterCount ?: 0,
                    loading = false
                )
            }
        }
    }

    /** Runs one query at a time; the last one asked for wins. */
    private fun startOnly(query: suspend () -> Unit) {
        job?.cancel()
        job = viewModelScope.launch {
            try {
                query()
            } catch (e: DomainException) {
                _state.update { it.copy(loading = false, errorCode = e.code) }
            }
        }
    }
}

private fun bannerOf(entry: PickerEntry): PickerBanner? {
    val notAvailable = entry.notAvailable ?: return null
    return when (val missing = notAvailable.availability) {
        is PassageAvailability.BookMissing -> PickerBanner.BookMissing(
            versionName = entry.version.name,
            requestedBookName = missing.requestedBookName,
            requestedBook = missing.requestedBook,
            requestedChapter = missing.requestedChapter,
            currentLabel = notAvailable.currentLabel
        )

        is PassageAvailability.ChapterMissing -> PickerBanner.ChapterMissing(
            versionName = entry.version.name,
            bookName = missing.book.name,
            requestedChapter = missing.requestedChapter,
            chapterCount = missing.book.chapterCount,
            currentLabel = notAvailable.currentLabel
        )

        is PassageAvailability.Available -> null
    }
}
