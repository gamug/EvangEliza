package io.github.gamug.evangeliza.core.reference

private const val MAX_TEXT_LENGTH = 80
private const val MAX_NUMBER = 999
private const val NUMBER = """\d{1,3}"""
private const val DASH = """[-–—]"""

/**
 * The book, chapter and verses a text names. Only [book] and [chapter] are always set.
 * - `Juan 3` has no verse and no end.
 * - `Juan 3:16` sets [verseStart].
 * - `Juan 3:16-18` sets [verseStart] and [verseEnd].
 * - `Juan 3:16-4:2` sets [verseStart], [chapterEnd] and [verseEnd].
 * - `Juan 3-4` sets [chapterEnd] only: the chapters 3 to 4.
 */
data class ParsedReference(
    val book: Int,
    val chapter: Int,
    val verseStart: Int?,
    val chapterEnd: Int?,
    val verseEnd: Int?
)

// The book is everything before the last chapter number, so the digit of "1 Juan" stays in the book.
private val REFERENCE = Regex(
    """\s*(?<book>.+?)\s*(?<c1>$NUMBER)(?:\s*[:.]\s*(?<v1>$NUMBER))?""" +
        """(?:\s*$DASH\s*(?:(?<c2>$NUMBER)\s*[:.]\s*)?(?<v2>$NUMBER))?\s*[.;]?\s*"""
)

/**
 * Reads a Spanish Bible reference such as "Juan 3:16" or "1 Co 13:4-7" (WI-023, FR-016). The whole text must be a
 * reference: a book name alone, a reference followed by other words, or a text with a comma between the numbers
 * is not one. The result is only shaped: whether the chapter or verse exists is for the caller, who has the version.
 */
class ReferenceParser(private val index: BookNameIndex) {
    /** The reference [text] names, or null when it is not a reference or names no known book. */
    fun parse(text: String): ParsedReference? =
        if (text.length > MAX_TEXT_LENGTH) null else REFERENCE.matchEntire(text)?.let { build(it) }

    private fun build(match: MatchResult): ParsedReference? {
        val book = index.bookOf(BookKey.of(match.groups["book"]?.value.orEmpty()))
        val chapter = match.number("c1")
        val verseStart = match.number("v1")
        val chapterEnd = match.number("c2")
        val verseEnd = match.number("v2")
        val numbers = listOfNotNull(chapter, verseStart, chapterEnd, verseEnd)
        val shaped =
            numbers.all { it in 1..MAX_NUMBER } && (verseStart != null || chapterEnd == null)
        return when {
            book == null || chapter == null || !shaped -> null
            verseStart == null -> ParsedReference(book, chapter, null, verseEnd, null)
            else -> ParsedReference(book, chapter, verseStart, chapterEnd, verseEnd)
        }
    }

    private fun MatchResult.number(name: String): Int? = groups[name]?.value?.toIntOrNull()
}
