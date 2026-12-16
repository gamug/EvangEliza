package io.github.gamug.evangeliza.core.tokenizer.parity

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction

/** One verse row of a bible CSV. */
internal data class Verse(
    val id: Int,
    val book: String,
    val chapter: String,
    val verse: String,
    val text: String
)

/** A setup or input problem; the message is the one printed to the developer. */
internal class ParityInputException(message: String, cause: Throwable? = null) :
    RuntimeException(message, cause)

/** The fields of one CSV record and the physical line where the record ends (Python `line_num`). */
internal data class CsvRecord(val fields: List<String>, val line: Int)

/**
 * Reads CSV records like Python `csv.reader` with the excel dialect and `newline=""`, but stricter:
 * a quote inside an unquoted field, text after a closing quote and the end of the text inside quotes fail.
 */
internal fun csvRecords(text: String, path: String): List<CsvRecord> =
    CsvScanner(text, path).records()

private class CsvScanner(private val text: String, private val path: String) {
    private var pos = 0
    private var breaks = 0

    fun records(): List<CsvRecord> {
        val records = ArrayList<CsvRecord>()
        while (pos < text.length) records.add(nextRecord())
        return records
    }

    private fun nextRecord(): CsvRecord {
        val fields = ArrayList<String>()
        if (!atBreak()) {
            do {
                fields.add(readField())
                val more = pos < text.length && text[pos] == ','
                if (more) pos++
            } while (more)
        }
        if (pos >= text.length) return CsvRecord(fields, breaks + 1)
        consumeBreak()
        return CsvRecord(fields, breaks)
    }

    private fun atBreak() = pos < text.length && (text[pos] == '\n' || text[pos] == '\r')

    /** Consumes one line break: LF, CR LF or CR. */
    private fun consumeBreak() {
        if (text[pos] == '\r' && pos + 1 < text.length && text[pos + 1] == '\n') pos++
        pos++
        breaks++
    }

    private fun readField(): String =
        if (pos < text.length && text[pos] == '"') readQuoted() else readPlain()

    private fun readPlain(): String {
        val start = pos
        while (pos < text.length && text[pos] != ',' && !atBreak()) {
            if (text[pos] == '"') fail("a quote inside an unquoted field")
            pos++
        }
        return text.substring(start, pos)
    }

    private fun readQuoted(): String {
        pos++
        val field = StringBuilder()
        while (true) {
            if (pos >= text.length) fail("the end of the file inside a quoted field")
            val c = text[pos]
            when {
                c == '"' && pos + 1 < text.length && text[pos + 1] == '"' -> {
                    field.append('"')
                    pos += 2
                }

                c == '"' -> {
                    pos++
                    checkAfterClosingQuote()
                    return field.toString()
                }

                c == '\n' || c == '\r' -> {
                    val start = pos
                    consumeBreak()
                    field.append(text, start, pos)
                }

                else -> {
                    field.append(c)
                    pos++
                }
            }
        }
    }

    private fun checkAfterClosingQuote() {
        if (pos < text.length && text[pos] != ',' && !atBreak()) fail("text after a closing quote")
    }

    private fun fail(what: String): Nothing =
        throw ParityInputException("FAILED: $path:${breaks + 1}: $what")
}

internal object BibleCsv {
    val HEADER = listOf("Verse ID", "Book Name", "Book Number", "Chapter", "Verse", "Text")

    private val BOM = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
    private val DIGITS = Regex("[0-9]+")

    /** The verses of a bible CSV in file order, with the same checks and messages as the Python oracle. */
    fun parse(bytes: ByteArray, path: String): List<Verse> {
        val records = csvRecords(decode(bytes, path), path)
        val verses = ArrayList<Verse>()
        val seen = HashSet<Int>()
        var headerFound = false
        for (record in records) {
            if (!headerFound) {
                headerFound = checkBeforeHeader(record, path)
            } else {
                verses.add(toVerse(record, path, seen))
            }
        }
        if (!headerFound) {
            val shown = HEADER.joinToString(", ", "[", "]") { "'$it'" }
            throw ParityInputException("FAILED: $path: the header row $shown was not found")
        }
        return verses
    }

    private fun decode(bytes: ByteArray, path: String): String {
        val start = if (bytes.size >= BOM.size &&
            bytes.copyOf(BOM.size).contentEquals(BOM)
        ) {
            BOM.size
        } else {
            0
        }
        val decoder =
            Charsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
        return try {
            decoder.decode(ByteBuffer.wrap(bytes, start, bytes.size - start)).toString()
        } catch (error: CharacterCodingException) {
            throw ParityInputException("FAILED: $path is not valid UTF-8: ${error.message}", error)
        }
    }

    /** True when [record] is the header; a row of 2 or more fields before the header fails. */
    private fun checkBeforeHeader(record: CsvRecord, path: String): Boolean {
        if (record.fields == HEADER) return true
        if (record.fields.size > 1) {
            throw ParityInputException(
                "FAILED: $path:${record.line}: expected the header row before verses"
            )
        }
        return false
    }

    private fun toVerse(record: CsvRecord, path: String, seen: MutableSet<Int>): Verse {
        val where = "$path:${record.line}"
        val row = record.fields
        if (row.size != HEADER.size) {
            throw ParityInputException(
                "FAILED: $where: expected ${HEADER.size} fields, found ${row.size}"
            )
        }
        val id = parseId(row[0], where)
        if (!seen.add(id)) rowFailure(where, "duplicate Verse ID $id")
        if (row[5].isEmpty()) rowFailure(where, "empty Text")
        return Verse(id, row[1], row[3], row[4], row[5])
    }

    private fun rowFailure(where: String, what: String): Nothing =
        throw ParityInputException("FAILED: $where: $what")

    private fun parseId(field: String, where: String): Int {
        if (!DIGITS.matches(field)) {
            throw ParityInputException("FAILED: $where: Verse ID '$field' is not digits only")
        }
        return field.toIntOrNull()
            ?: throw ParityInputException(
                "FAILED: $where: Verse ID '$field' is above ${Int.MAX_VALUE}"
            )
    }
}
