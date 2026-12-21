package io.github.gamug.evangeliza.core.reference

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val GENESIS = 1
private const val PSALMS = 19
private const val SONG = 22
private const val JOHN = 43
private const val FIRST_CORINTHIANS = 46
private const val FIRST_JOHN = 62

class ReferenceParserTest {
    private val parser = ReferenceParser(BookNameIndex.build(emptyList()))

    private fun ref(
        book: Int,
        chapter: Int,
        verseStart: Int? = null,
        chapterEnd: Int? = null,
        verseEnd: Int? = null
    ) = ParsedReference(book, chapter, verseStart, chapterEnd, verseEnd)

    @Test
    fun aBookChapterAndVerse() {
        val expected = ref(JOHN, 3, 16)

        for (text in listOf(
            "Juan 3:16",
            "Jn 3:16",
            "juan 3.16",
            "JUAN 3:16",
            "  Juan 3 : 16 ",
            "Juan 3:16."
        )) {
            assertEquals(text, expected, parser.parse(text))
        }
    }

    @Test
    fun aWholeChapter() {
        assertEquals(ref(FIRST_CORINTHIANS, 13), parser.parse("1 Corintios 13"))
        assertEquals(ref(PSALMS, 23), parser.parse("Salmos 23"))
    }

    @Test
    fun aNumberedBookKeepsItsDigitInTheBook() {
        assertEquals(ref(FIRST_CORINTHIANS, 13, 4), parser.parse("1Co 13:4"))
        assertEquals(ref(FIRST_JOHN, 4, 8), parser.parse("1 Juan 4:8"))
        assertEquals(ref(FIRST_JOHN, 3), parser.parse("1 Juan 3"))
        assertEquals(ref(FIRST_JOHN, 4, 8), parser.parse("Primera de Juan 4:8"))
        assertEquals(ref(FIRST_JOHN, 4, 8), parser.parse("I Juan 4:8"))
        assertEquals(ref(FIRST_JOHN, 4, 8), parser.parse("1º Juan 4:8"))
        assertEquals(ref(FIRST_JOHN, 4, 8), parser.parse("1 Jn 4:8"))
        assertEquals(ref(FIRST_JOHN, 4, 8), parser.parse("1Jn 4:8"))
    }

    @Test
    fun aVerseRange() {
        assertEquals(ref(GENESIS, 1, 1, null, 3), parser.parse("Gén 1:1-3"))
        assertEquals(ref(GENESIS, 1, 1, null, 3), parser.parse("Génesis 1:1–3"))
        assertEquals(ref(GENESIS, 1, 1, null, 3), parser.parse("Génesis 1:1 — 3"))
        assertEquals(ref(PSALMS, 119, 105, null, 107), parser.parse("Sal 119:105-107"))
    }

    @Test
    fun aRangeThatCrossesChapters() {
        assertEquals(ref(JOHN, 3, 16, 4, 2), parser.parse("Juan 3:16-4:2"))
    }

    @Test
    fun aChapterRangeHasNoVerses() {
        assertEquals(ref(JOHN, 3, null, 4, null), parser.parse("Juan 3-4"))
    }

    @Test
    fun anAbbreviationOfAWordLikeBook() {
        assertEquals(ref(SONG, 2, 1), parser.parse("Cnt 2:1"))
    }

    @Test
    fun aTextThatIsNotAReferenceIsNull() {
        val texts = listOf(
            "el amor de Dios",
            "Juan",
            "Salmos",
            "Judas",
            "3:16",
            "316",
            "Juan 3:16 amor",
            "amor Juan 3:16",
            "Juan 0:1",
            "Juan 3:0",
            "Juan 1000",
            "Juan 3,16",
            "Juan 3:16-",
            "Juan 3-4:2",
            "Libro 3:16",
            "",
            "   "
        )

        for (text in texts) assertNull(text, parser.parse(text))
    }

    @Test
    fun aVeryLongTextIsNotAReference() {
        assertNull(parser.parse("Juan ".repeat(100) + "3:16"))
    }

    @Test
    fun aNameOfTheVersionTakesPrecedenceOverAnAlias() {
        // The version calls book 7 "Jn": its own name wins over the alias of John.
        val own = ReferenceParser(BookNameIndex.build(listOf(7 to "Jn")))

        assertEquals(ref(7, 3, 16), own.parse("Jn 3:16"))
        assertEquals(ref(JOHN, 3, 16), own.parse("Juan 3:16"))
    }

    @Test
    fun aNameOfTheVersionIsKnownEvenWithoutAnAlias() {
        val own = ReferenceParser(BookNameIndex.build(listOf(JOHN to "Evangelio de Juan")))

        assertEquals(ref(JOHN, 3, 16), own.parse("Evangelio de Juan 3:16"))
    }
}
