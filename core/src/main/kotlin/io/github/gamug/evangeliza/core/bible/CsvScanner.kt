package io.github.gamug.evangeliza.core.bible

import java.io.Reader
import java.nio.charset.CharacterCodingException

private const val END = -1
private const val QUOTE = '"'.code
private const val COMMA = ','.code
private const val CR = '\r'.code
private const val LF = '\n'.code

/** One CSV record and the line on which it starts. */
internal data class CsvRecord(val line: Int, val fields: List<String>)

/**
 * A streaming, strict RFC 4180 scanner: fields separated by commas, records ended by LF or CRLF, and quoted fields
 * with `""` for a quote. Blank lines are skipped. A quote anywhere else is an error.
 */
internal class CsvScanner(private val reader: Reader, private val source: String) {
    private var line = 1
    private var pushedBack: Int? = null

    /** The line that the scanner has reached; at the end of the input, the line after the last one. */
    val currentLine: Int get() = line

    /** The next record, or null at the end of the input. */
    fun nextRecord(): CsvRecord? {
        var first = read()
        while (isLineEnd(first)) {
            first = read()
        }
        return if (first == END) null else readRecord(first)
    }

    private fun readRecord(first: Int): CsvRecord {
        val start = line
        val fields = mutableListOf<String>()
        val field = StringBuilder()
        var next = first
        while (true) {
            val separator = if (next == QUOTE) readQuoted(field) else readUnquoted(next, field)
            fields.add(field.toString())
            field.setLength(0)
            if (separator != COMMA) {
                return CsvRecord(start, fields)
            }
            next = read()
        }
    }

    /** Reads a field up to its separator; returns [COMMA] or, once the record has ended, another value. */
    private fun readUnquoted(first: Int, field: StringBuilder): Int {
        var next = first
        while (next != COMMA && next != END && !isLineEnd(next)) {
            if (next == QUOTE) fail(BibleCsvError.QUOTE_IN_UNQUOTED_FIELD, line)
            field.append(next.toChar())
            next = read()
        }
        return next
    }

    /** Reads a field whose opening quote is already consumed; returns like [readUnquoted]. */
    private fun readQuoted(field: StringBuilder): Int {
        val opened = line
        while (true) {
            val next = read()
            if (next == END) fail(BibleCsvError.UNTERMINATED_QUOTE, opened)
            if (next == QUOTE) {
                val after = read()
                if (after != QUOTE) return closeQuoted(after)
            }
            if (next == LF) line++
            field.append(next.toChar())
        }
    }

    private fun closeQuoted(after: Int): Int {
        if (after != COMMA && after != END && !isLineEnd(after)) {
            fail(BibleCsvError.TEXT_AFTER_QUOTE, line)
        }
        return after
    }

    /** True for LF and for CRLF, which it consumes; it counts the line. */
    private fun isLineEnd(char: Int): Boolean {
        var end = char == LF
        if (char == CR) {
            val after = read()
            end = after == LF
            if (!end) pushedBack = after
        }
        if (end) line++
        return end
    }

    private fun read(): Int {
        val pending = pushedBack
        if (pending != null) {
            pushedBack = null
            return pending
        }
        return try {
            reader.read()
        } catch (e: CharacterCodingException) {
            throw BibleCsvFormatException(source, line, BibleCsvError.INVALID_UTF8, e)
        }
    }

    private fun fail(reason: BibleCsvError, at: Int): Nothing =
        throw BibleCsvFormatException(source, at, reason)
}
