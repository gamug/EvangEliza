package io.github.gamug.evangeliza.core.bible

private val CANONICAL_VERSE_ID = Regex("([1-9][0-9]*)-([1-9][0-9]*)-([1-9][0-9]*)")

/**
 * The identity of a verse (adr-009), written `book-chapter-verse` in canonical decimal form. Books are numbered 1 to
 * 66, so the same id names the same verse in every version. Ids order by book, then chapter, then verse.
 */
data class VerseId(val book: Int, val chapter: Int, val verse: Int) : Comparable<VerseId> {
    init {
        require(book in FIRST_BOOK..LAST_BOOK) { "book out of range: $book" }
        require(chapter >= 1) { "chapter out of range: $chapter" }
        require(verse >= 1) { "verse out of range: $verse" }
    }

    override fun compareTo(other: VerseId): Int =
        compareValuesBy(this, other, VerseId::book, VerseId::chapter, VerseId::verse)

    override fun toString(): String = "$book-$chapter-$verse"

    companion object {
        /** Parses the canonical form; throws [IllegalArgumentException] for anything else. */
        fun parse(value: String): VerseId {
            val match =
                requireNotNull(CANONICAL_VERSE_ID.matchEntire(value)) { "not a verse id: $value" }
            val (book, chapter, verse) = match.destructured
            return VerseId(book.toInt(), chapter.toInt(), verse.toInt())
        }
    }
}
