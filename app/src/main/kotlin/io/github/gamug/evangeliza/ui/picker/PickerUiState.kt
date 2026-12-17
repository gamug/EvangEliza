package io.github.gamug.evangeliza.ui.picker

import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.reading.BookInfo
import io.github.gamug.evangeliza.domain.reading.ChapterRef

/** The step of the picker: book, then chapter, then the optional verse. */
sealed interface PickerStep {
    data object Books : PickerStep

    data class Chapters(val book: BookInfo) : PickerStep

    data class Verses(val book: BookInfo, val chapter: Int, val verseCount: Int) : PickerStep
}

/** The S-05 message about a passage the version does not hold. */
sealed interface PickerBanner {
    val versionName: String
    val currentLabel: String

    /** [requestedBookName] is null when no stored version has the book. */
    data class BookMissing(
        override val versionName: String,
        val requestedBookName: String?,
        val requestedBook: Int,
        val requestedChapter: Int,
        override val currentLabel: String
    ) : PickerBanner

    data class ChapterMissing(
        override val versionName: String,
        val bookName: String,
        val requestedChapter: Int,
        val chapterCount: Int,
        override val currentLabel: String
    ) : PickerBanner
}

data class PickerUiState(
    val versionName: String = "",
    val currentBook: Int = 0,
    val ntOnlyNote: Boolean = false,
    val step: PickerStep = PickerStep.Books,
    val books: List<BookInfo> = emptyList(),
    /** The chapters of the book whose chapters are shown. */
    val chapterCount: Int = 0,
    val banner: PickerBanner? = null,
    val loading: Boolean = true,
    /** Why the last query failed; null when it did not. */
    val errorCode: ErrorCode? = null
) {
    val error: Boolean get() = errorCode != null

    /** Whether leaving closes the picker rather than going back a step. */
    val closes: Boolean
        get() = loading || error || banner != null || step == PickerStep.Books
}

/** The chosen passage; [verse] is null for the whole chapter. */
data class PickerChoice(val ref: ChapterRef, val verse: Int?)

enum class PickerBack { Moved, Close }
