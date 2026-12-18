package io.github.gamug.evangeliza.core.index

import io.github.gamug.evangeliza.core.bible.FIRST_BOOK
import io.github.gamug.evangeliza.core.bible.LAST_BOOK
import io.github.gamug.evangeliza.core.bible.VerseId

private const val BOOK_FACTOR = 1_000_000
private const val CHAPTER_FACTOR = 1_000
private const val MAX_PART = 999

/** Packed verse ids, `book x 1000000 + chapter x 1000 + verse`, as stored in the index (adr-019). */
object VerseIdTable {
    /** Throws [IllegalArgumentException] when chapter or verse is above 999. */
    fun pack(id: VerseId): Int {
        require(id.chapter <= MAX_PART && id.verse <= MAX_PART) {
            "chapter or verse above $MAX_PART: $id"
        }
        return id.book * BOOK_FACTOR + id.chapter * CHAPTER_FACTOR + id.verse
    }

    /** Returns null for a value that is not a packed id: book outside 1..66, or chapter or verse outside 1..999. */
    fun unpack(value: Int): VerseId? {
        val book = value / BOOK_FACTOR
        val chapter = value / CHAPTER_FACTOR % CHAPTER_FACTOR
        val verse = value % CHAPTER_FACTOR
        val valid =
            value > 0 && book in FIRST_BOOK..LAST_BOOK && chapter in 1..MAX_PART &&
                verse in 1..MAX_PART
        return if (valid) VerseId(book, chapter, verse) else null
    }

    /** True when every value is a valid packed id and the values are strictly increasing. */
    fun isCanonical(values: IntArray): Boolean {
        for (i in values.indices) {
            if (unpack(values[i]) == null || (i > 0 && values[i] <= values[i - 1])) return false
        }
        return true
    }
}
