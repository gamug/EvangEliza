package io.github.gamug.evangeliza.data.search

import androidx.room.RoomRawQuery

private const val SELECT =
    "SELECT book, chapter, verse, text FROM verse WHERE version_code = ?"
private const val WORD_CONDITION = " AND instr(' ' || normalized_text || ' ', ?) > 0"
private const val ORDER_AND_LIMIT = " ORDER BY book, chapter, verse LIMIT ?"

/** The scan SQL for [wordCount] words. Every value is a bound parameter; nothing is concatenated. */
internal fun exactScanSql(wordCount: Int): String {
    require(wordCount >= 1) { "at least one word" }
    return SELECT + WORD_CONDITION.repeat(wordCount) + ORDER_AND_LIMIT
}

/** The scan query: binds the version, each word as ' word ', then the limit. */
internal fun exactScanQuery(versionCode: String, words: List<String>, limit: Int): RoomRawQuery {
    require(words.all { WORD.matches(it) }) { "a word holds letters and digits only" }
    return RoomRawQuery(exactScanSql(words.size)) { statement ->
        statement.bindText(1, versionCode)
        words.forEachIndexed { index, word -> statement.bindText(index + 2, " $word ") }
        statement.bindLong(words.size + 2, limit.toLong())
    }
}

private val WORD = Regex("^[\\p{L}\\p{N}]+$")
