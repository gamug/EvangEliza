package io.github.gamug.evangeliza.core.bible

/** Why a Bible CSV file was rejected. */
enum class BibleCsvError {
    INVALID_UTF8,
    MISSING_TITLE,
    MISSING_LICENSE,
    MISSING_HEADER,
    BAD_HEADER,
    FIELD_COUNT,
    BAD_NUMBER,
    BOOK_OUT_OF_RANGE,

    /** The Book Name or the Text of a row is blank. */
    EMPTY_TEXT,
    OUT_OF_ORDER,
    BOOK_NAME_CHANGED,
    UNTERMINATED_QUOTE,
    TEXT_AFTER_QUOTE,
    QUOTE_IN_UNQUOTED_FIELD
}

/**
 * A malformed Bible CSV file. The message holds the source name, the line number and the reason only, never field
 * contents, because the text is licensed and the message may be logged.
 */
class BibleCsvFormatException(
    val source: String,
    val line: Int,
    val reason: BibleCsvError,
    cause: Throwable? = null
) : IllegalArgumentException("$source line $line: $reason", cause)
