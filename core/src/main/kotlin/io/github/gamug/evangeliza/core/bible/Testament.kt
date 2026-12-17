package io.github.gamug.evangeliza.core.bible

internal const val FIRST_BOOK = 1
internal const val LAST_BOOK = 66
private const val LAST_OLD_TESTAMENT_BOOK = 39

/** A testament with the fixed code that is stored for it (adr-016). */
enum class Testament(val code: String) {
    OLD("old"),
    NEW("new")
}

/** The testament of a book number from 1 to 66. */
fun testamentOf(book: Int): Testament {
    require(book in FIRST_BOOK..LAST_BOOK) { "book out of range: $book" }
    return if (book <= LAST_OLD_TESTAMENT_BOOK) Testament.OLD else Testament.NEW
}
