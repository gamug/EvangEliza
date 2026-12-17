package io.github.gamug.evangeliza.ui.reader

import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.reading.Chapter

/** What the reader shows. A [label] is "Book N", empty while the book name is unknown. */
sealed interface ReaderUiState {
    data class Loading(val label: String) : ReaderUiState

    data class Loaded(
        val chapter: Chapter,
        val scrollToVerse: Int?,
        /** Identifies the selection that produced this chapter. */
        val requestId: Long,
        /** Another chapter is being loaded while this one stays on screen. */
        val pending: Boolean = false
    ) : ReaderUiState

    data class Error(val label: String, val code: ErrorCode) : ReaderUiState
}
