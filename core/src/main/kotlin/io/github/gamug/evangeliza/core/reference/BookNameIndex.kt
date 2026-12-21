package io.github.gamug.evangeliza.core.reference

/**
 * Which book a written name means (WI-023): the keys of the 66 alias sets plus the names a version gives its books.
 * Keys match exactly; there is no prefix matching. It knows all 66 books, even when the version holds only some, so
 * "Génesis 1:1" in a New Testament version is recognized as a reference to a book the version lacks.
 */
class BookNameIndex private constructor(private val books: Map<String, Int>) {
    /** The book number of a [BookKey], or null when no book has that name. */
    fun bookOf(key: String): Int? = books[key]

    companion object {
        /**
         * [versionBooks] are (book number, name) pairs as the version stores them. A stored name takes precedence
         * over the alias of another book: that alias is dropped, so the version's own naming is never overridden.
         */
        fun build(
            versionBooks: List<Pair<Int, String>>,
            aliases: Map<String, Int> = BookAliases.keys
        ): BookNameIndex {
            val own = LinkedHashMap<String, Int>()
            for ((number, name) in versionBooks.sortedBy { it.first }) {
                val key = BookKey.of(name)
                if (key.isNotEmpty()) own.putIfAbsent(key, number)
            }
            return BookNameIndex(aliases + own)
        }
    }
}
