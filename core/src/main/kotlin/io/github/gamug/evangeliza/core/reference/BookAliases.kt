package io.github.gamug.evangeliza.core.reference

import io.github.gamug.evangeliza.core.bible.FIRST_BOOK
import io.github.gamug.evangeliza.core.bible.LAST_BOOK

private const val RESOURCE = "/io/github/gamug/evangeliza/core/reference/book-aliases.tsv"

/** Why a book-alias table was rejected. */
enum class BookAliasesError {
    FIELD_COUNT,
    BOOK_NUMBER,
    EMPTY_KEY,
    DIGITS_ONLY_KEY,
    KEY_OF_TWO_BOOKS,
    BOOK_WITHOUT_ALIAS
}

/** A malformed alias table. [line] is the 1-based line of the offending entry; 0 when no single line is at fault. */
class BookAliasesException(val reason: BookAliasesError, val line: Int) :
    IllegalArgumentException("line $line: $reason")

/**
 * The Spanish names and abbreviations of the 66 books (WI-023), loaded once from the TSV resource: lines of
 * `book TAB alias`, UTF-8, with `#` comment lines. [keys] maps the [BookKey] of every alias to its book number.
 */
object BookAliases {
    val keys: Map<String, Int> by lazy {
        val stream =
            checkNotNull(BookAliases::class.java.getResourceAsStream(RESOURCE)) {
                "Missing resource $RESOURCE"
            }
        parse(stream.use { it.readBytes().toString(Charsets.UTF_8) })
    }

    /**
     * Parses and checks a table: every book from 1 to 66 has an alias, no key is empty or only digits, and no key
     * names two books. A key repeated for the same book is harmless. Line ends may be LF or CRLF.
     */
    fun parse(text: String): Map<String, Int> {
        val keys = LinkedHashMap<String, Int>()
        val lines = text.replace("\r\n", "\n").split('\n')
        for ((index, line) in lines.withIndex()) {
            if (line.isEmpty() || line.startsWith("#")) continue
            val (book, alias) = fields(line, index + 1)
            val key = BookKey.of(alias)
            checkKey(key, index + 1)
            if (keys.getOrPut(key) { book } != book) {
                throw BookAliasesException(BookAliasesError.KEY_OF_TWO_BOOKS, index + 1)
            }
        }
        if (keys.values.toSet() != (FIRST_BOOK..LAST_BOOK).toSet()) {
            throw BookAliasesException(BookAliasesError.BOOK_WITHOUT_ALIAS, 0)
        }
        return keys
    }

    private fun fields(line: String, number: Int): Pair<Int, String> {
        val parts = line.split('\t')
        if (parts.size != 2) throw BookAliasesException(BookAliasesError.FIELD_COUNT, number)
        val book = parts[0].toIntOrNull()
        if (book == null || book !in FIRST_BOOK..LAST_BOOK) {
            throw BookAliasesException(BookAliasesError.BOOK_NUMBER, number)
        }
        return book to parts[1]
    }

    private fun checkKey(key: String, number: Int) {
        if (key.isEmpty()) throw BookAliasesException(BookAliasesError.EMPTY_KEY, number)
        if (key.all { it.isDigit() }) {
            throw BookAliasesException(BookAliasesError.DIGITS_ONLY_KEY, number)
        }
    }
}
