package io.github.gamug.evangeliza.ui.reader

import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.annotations.ChapterAnnotations
import io.github.gamug.evangeliza.domain.reading.Chapter
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.ui.reader.menu.ShownMarks

/** What the reader shows. A [label] is "Book N", empty while the book name is unknown. */
sealed interface ReaderUiState {
    data class Loading(val label: String) : ReaderUiState

    data class Loaded(
        val chapter: Chapter,
        val scrollToVerse: Int?,
        /** Identifies the selection that produced this chapter. */
        val requestId: Long,
        /** Another chapter is being loaded while this one stays on screen. */
        val pending: Boolean = false,
        /** The bookmarks, highlights and notes of [chapter]; null until they are loaded. */
        val marks: ChapterAnnotations? = null
    ) : ReaderUiState

    data class Error(val label: String, val code: ErrorCode) : ReaderUiState
}

/** The state with [shown] as the marks of its chapter, when they are the marks of that chapter. */
internal fun ReaderUiState.withMarks(shown: ShownMarks?): ReaderUiState {
    if (this !is ReaderUiState.Loaded || shown == null) return this
    val ref = ChapterRef(chapter.book.number, chapter.number)
    val same = shown.versionCode == chapter.version.code && shown.ref == ref
    return if (same) copy(marks = shown.annotations) else this
}
