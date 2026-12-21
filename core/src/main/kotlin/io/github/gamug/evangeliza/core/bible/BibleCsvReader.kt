package io.github.gamug.evangeliza.core.bible

import java.io.Closeable
import java.io.InputStream

internal val COLUMNS =
    listOf("Verse ID", "Book Name", "Book Number", "Chapter", "Verse", "Text")

/** The two lines before the column names. */
data class BibleCsvHeader(val title: String, val licenseNote: String)

/** One verse row. [line] is where it starts in the file; [text] is verbatim. */
data class BibleCsvRow(val line: Int, val bookName: String, val verseId: VerseId, val text: String)

/**
 * Reads a Bible CSV file as a stream: a title line, a license line, the column names
 * `Verse ID, Book Name, Book Number, Chapter, Verse, Text` and one row per verse. The input is UTF-8, with an optional
 * BOM. Rows must be in strictly increasing (book, chapter, verse) order, with one name per book number. The CSV
 * "Verse ID" is a running number within one file, so it is checked to be digits and then ignored.
 *
 * Every defect throws [BibleCsvFormatException]. The reader owns [input] and closes it, also when the header is bad.
 */
class BibleCsvReader(private val input: InputStream, private val source: String) : Closeable {
    private val scanner = CsvScanner(Utf8LineReader(input), source)
    private val parser = BibleCsvRowParser(source)

    val header: BibleCsvHeader = readHeaderOrClose()

    private val rows =
        generateSequence { scanner.nextRecord()?.let(parser::parse) }.constrainOnce()

    /** The verse rows, read on demand. The sequence can be consumed once. */
    fun rows(): Sequence<BibleCsvRow> = rows

    override fun close() = input.close()

    private fun readHeaderOrClose(): BibleCsvHeader {
        var read = false
        try {
            return readHeader().also { read = true }
        } finally {
            if (!read) input.close()
        }
    }

    private fun readHeader(): BibleCsvHeader {
        val title = singleField(BibleCsvError.MISSING_TITLE)
        val licenseNote = singleField(BibleCsvError.MISSING_LICENSE)
        val columns = scanner.nextRecord() ?: fail(BibleCsvError.MISSING_HEADER)
        if (columns.fields != COLUMNS) fail(BibleCsvError.BAD_HEADER, columns.line)
        return BibleCsvHeader(title, licenseNote)
    }

    private fun singleField(missing: BibleCsvError): String {
        val record = scanner.nextRecord() ?: fail(missing)
        return record.fields.singleOrNull() ?: fail(missing, record.line)
    }

    private fun fail(reason: BibleCsvError, line: Int = scanner.currentLine): Nothing =
        throw BibleCsvFormatException(source, line, reason)
}
