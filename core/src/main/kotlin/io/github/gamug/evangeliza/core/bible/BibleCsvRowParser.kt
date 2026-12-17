package io.github.gamug.evangeliza.core.bible

private const val FIRST_PART = 3

/** Turns the records after the column names into rows and checks their order. One parser reads one file. */
internal class BibleCsvRowParser(private val source: String) {
    private var previous: BibleCsvRow? = null

    fun parse(record: CsvRecord): BibleCsvRow {
        val line = record.line
        if (record.fields.size != COLUMNS.size) fail(BibleCsvError.FIELD_COUNT, line)
        val (runningId, bookName, book) = record.fields
        val (chapter, verse, text) = record.fields.drop(FIRST_PART)
        if (!isDigits(runningId)) fail(BibleCsvError.BAD_NUMBER, line)
        val bookNumber = number(book, line)
        if (bookNumber !in FIRST_BOOK..LAST_BOOK) fail(BibleCsvError.BOOK_OUT_OF_RANGE, line)
        val verseId = VerseId(bookNumber, positive(chapter, line), positive(verse, line))
        if (bookName.isBlank() || text.isBlank()) fail(BibleCsvError.EMPTY_TEXT, line)
        return BibleCsvRow(line, bookName, verseId, text).also(::checkSequence)
    }

    private fun checkSequence(row: BibleCsvRow) {
        val last = previous
        if (last != null) {
            if (row.verseId <= last.verseId) fail(BibleCsvError.OUT_OF_ORDER, row.line)
            if (row.verseId.book == last.verseId.book && row.bookName != last.bookName) {
                fail(BibleCsvError.BOOK_NAME_CHANGED, row.line)
            }
        }
        previous = row
    }

    private fun isDigits(value: String): Boolean =
        value.isNotEmpty() && value.all { it in '0'..'9' }

    private fun number(value: String, line: Int): Int =
        value.takeIf(::isDigits)?.toIntOrNull() ?: fail(BibleCsvError.BAD_NUMBER, line)

    private fun positive(value: String, line: Int): Int =
        number(value, line).takeIf { it > 0 } ?: fail(BibleCsvError.BAD_NUMBER, line)

    private fun fail(reason: BibleCsvError, line: Int): Nothing =
        throw BibleCsvFormatException(source, line, reason)
}
