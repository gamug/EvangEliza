package io.github.gamug.evangeliza.ui.reader.menu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.annotations.Annotations
import io.github.gamug.evangeliza.domain.annotations.ChapterAnnotations
import io.github.gamug.evangeliza.domain.annotations.SaveResult
import io.github.gamug.evangeliza.domain.annotations.StoredNote
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** The marks of the chapter [ref] as the version [versionCode] shows them. */
data class ShownMarks(
    val versionCode: String,
    val ref: ChapterRef,
    val annotations: ChapterAnnotations
)

/**
 * The marks of the chapter on screen and the writes of the verse menu. It lives as long as the
 * Leer graph, like the reader.
 */
class ChapterMarksViewModel(private val annotations: Annotations) : ViewModel() {
    private val shown = MutableStateFlow<ShownMarks?>(null)
    private val results = Channel<WriteOutcome>(Channel.BUFFERED)
    private var chapter: Chapter? = null
    private var loadedFor: Chapter? = null
    private var loading: Job? = null
    private var failed: MarkWrite? = null
    private val requested = MutableStateFlow<ListRequest?>(null)

    val marks: StateFlow<ShownMarks?> = shown.asStateFlow()
    val outcomes: Flow<WriteOutcome> = results.receiveAsFlow()

    /** What the list of bookmarks and notes asked of the reader, until it is consumed. */
    val listRequest: StateFlow<ListRequest?> = requested.asStateFlow()

    /**
     * Loads the marks of [chapter] unless they are already loaded for an equal chapter. A failed
     * read shows no marks and is tried again at the next show.
     */
    fun show(chapter: Chapter) {
        this.chapter = chapter
        if (loadedFor == chapter) return
        loading?.cancel()
        loading = viewModelScope.launch { load(chapter, keepOld = false) }
    }

    /**
     * Runs [write]. When it is stored the marks are read again before the outcome is sent, and a
     * failed read keeps the old marks. A failed write is kept for [retry].
     */
    fun write(write: MarkWrite) {
        viewModelScope.launch {
            when (run(write)) {
                is SaveResult.Saved -> {
                    failed = null
                    chapter?.let { load(it, keepOld = true) }
                    results.send(WriteOutcome(write, saved = true))
                }

                is SaveResult.SaveFailed -> {
                    failed = write
                    results.send(WriteOutcome(write, saved = false))
                }
            }
        }
    }

    /** Repeats the last write that failed; does nothing when there is none. */
    fun retry() {
        failed?.let { write(it) }
    }

    /** The whole note, or null when it is gone or cannot be read. */
    suspend fun note(id: Long): StoredNote? = try {
        annotations.notes.get(id)
    } catch (_: DomainException) {
        null
    }

    /** Keeps [request] until the reader has shown its chapter and consumed it. */
    fun requestFromList(request: ListRequest) {
        requested.value = request
    }

    fun consumeListRequest() {
        requested.value = null
    }

    private suspend fun load(chapter: Chapter, keepOld: Boolean) {
        try {
            val loaded = annotations.chapter(chapter)
            shown.value = ShownMarks(
                chapter.version.code,
                ChapterRef(chapter.book.number, chapter.number),
                loaded
            )
            loadedFor = chapter
        } catch (_: DomainException) {
            if (!keepOld) shown.value = null
            loadedFor = null
        }
    }

    private suspend fun run(write: MarkWrite): SaveResult<*> = when (write) {
        is MarkWrite.AddBookmarks -> annotations.bookmarks.add(write.ids)

        is MarkWrite.RemoveBookmarks -> annotations.bookmarks.remove(write.ids)

        is MarkWrite.ApplyHighlight ->
            annotations.highlights.apply(write.chapter, write.spans, write.color)

        is MarkWrite.RemoveHighlight -> annotations.highlights.remove(write.chapter, write.spans)

        is MarkWrite.AddNote -> annotations.notes.add(write.chapter, write.span, write.body)

        is MarkWrite.EditNote -> annotations.notes.edit(write.id, write.body)

        is MarkWrite.RemoveNote -> annotations.notes.remove(write.id)
    }
}
