package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.ReadingRepository
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.search.ResolveReference
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.RecordingAppLogger
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

private const val RVG = "rvg_2004"
private const val GENESIS = 1
private const val PSALMS = 19
private const val JOHN = 43
private const val FIRST_JOHN = 62
private const val FIRST_CORINTHIANS = 46
private const val FIVE_WORD_BOOK = 58
private const val SIX_WORD_BOOK = 59
private const val JUDE = 65
private const val VERSES = 30
private const val PSALM_23_VERSES = 6

private fun id(book: Int, chapter: Int, verse: Int) = VerseId(book, chapter, verse)

private fun verses(book: Int, chapter: Int, range: IntRange) = range.map { id(book, chapter, it) }

/** Test helper: reading that fails or is cancelled on chosen chapters, and counts nothing itself. */
private class FlakyReading(private val inner: FakeReadingRepository) :
    ReadingRepository by inner {
    val broken = mutableSetOf<ChapterRef>()
    var cancelOn: ChapterRef? = null
    var failCounts = false
    val reads = mutableListOf<ChapterRef>()

    override suspend fun verseCount(versionCode: String, ref: ChapterRef): Int {
        if (failCounts) throw DomainException(ErrorCode.STORAGE, "cannot count")
        return inner.verseCount(versionCode, ref)
    }

    override suspend fun verses(versionCode: String, ref: ChapterRef): List<Verse> {
        reads.add(ref)
        if (ref == cancelOn) throw CancellationException("cancelled")
        if (ref in broken) throw DomainException(ErrorCode.STORAGE, "cannot read")
        return inner.verses(versionCode, ref)
    }
}

class QuestionReferencesTest {
    private val base = fakeVersion(
        RVG,
        listOf(
            bookInfo(GENESIS, 50, "Génesis"),
            bookInfo(PSALMS, 150, "Salmo"),
            bookInfo(JOHN, 21, "Juan"),
            bookInfo(FIRST_JOHN, 5, "1 Juan"),
            bookInfo(FIRST_CORINTHIANS, 16, "1 Corintios"),
            bookInfo(FIVE_WORD_BOOK, 5, "Libro de la gran historia"),
            bookInfo(SIX_WORD_BOOK, 5, "Libro de la gran historia antigua"),
            bookInfo(JUDE, 1, "Judas")
        ),
        VERSES
    )
    private val psalm23 = ChapterRef(PSALMS, 23)
    private val fake = FakeReadingRepository(
        base.copy(
            verses = base.verses +
                (psalm23 to base.verses.getValue(psalm23).take(PSALM_23_VERSES))
        )
    )
    private val reading = FlakyReading(fake)
    private val resolve = ResolveReference(reading, RecordingAppLogger())
    private val references = QuestionReferences(resolve, reading)

    private suspend fun read(question: String) = references(question, RVG)

    @Test
    fun aReferenceAtTheStartTheMiddleAndTheEnd() = runTest {
        val john316 = listOf(id(JOHN, 3, 16))

        assertEquals(john316, read("Juan 3:16 dice mucho"))
        assertEquals(john316, read("Lo que dice Juan 3:16 es importante"))
        assertEquals(john316, read("Explícame Juan 3:16"))
    }

    @Test
    fun aLeadingAndATrailingMarkAreStripped() = runTest {
        assertEquals(listOf(id(JOHN, 3, 16)), read("¿Juan 3:16?"))
        assertEquals(listOf(id(JOHN, 3, 16)), read("¿Qué significa «Juan 3:16»?"))
        assertEquals(listOf(id(JOHN, 3, 16)), read("Mira (Juan 3:16)."))
    }

    @Test
    fun aVerseRangeGivesItsVerses() = runTest {
        assertEquals(verses(FIRST_JOHN, 4, 7..8), read("Explica 1 Juan 4:7-8 por favor"))
    }

    @Test
    fun aRangeWrittenWithSpacesIsReadWhole() = runTest {
        assertEquals(verses(JOHN, 3, 16..18), read("Juan 3:16 - 18"))
    }

    @Test
    fun aRangeAcrossChaptersGivesTheVersesOfBoth() = runTest {
        val expected = verses(JOHN, 3, 29..30) + verses(JOHN, 4, 1..2)

        assertEquals(expected, read("Juan 3:29-4:2"))
    }

    @Test
    fun theLongestRunWinsOverAShorterOneAtTheSameStart() = runTest {
        // "Juan 3:16" alone would give one verse; the whole run "Juan 3:16 - 18" gives three.
        assertEquals(3, read("Juan 3:16 - 18").size)
    }

    @Test
    fun aFirstJohnReferenceIsNotAlsoReadAsJohn() = runTest {
        assertEquals(listOf(id(FIRST_JOHN, 4, 7)), read("Qué dice 1 Juan 4:7"))
        assertEquals(listOf(id(JOHN, 4, 7)), read("Qué dice Juan 4:7"))
    }

    @Test
    fun aWholeChapterGivesAllItsVerses() = runTest {
        assertEquals(verses(PSALMS, 23, 1..PSALM_23_VERSES), read("Háblame del Salmo 23"))
    }

    @Test
    fun aLongChapterIsCutAtTheLimit() = runTest {
        val result = read("Juan 3")

        assertEquals(RetrievalLimits.MAX_NAMED_VERSES, result.size)
        assertEquals(verses(JOHN, 3, 1..RetrievalLimits.MAX_NAMED_VERSES), result)
    }

    @Test
    fun theScanStopsOnceTheLimitIsReached() = runTest {
        val result = read("Salmo 23 y Juan 3 y Génesis 1:1")

        val expected = verses(PSALMS, 23, 1..PSALM_23_VERSES) +
            verses(JOHN, 3, 1..(RetrievalLimits.MAX_NAMED_VERSES - PSALM_23_VERSES))
        assertEquals(expected, result)
    }

    @Test
    fun twoReferencesComeInTheOrderOfTheQuestion() = runTest {
        assertEquals(
            listOf(id(GENESIS, 1, 1), id(JOHN, 3, 16)),
            read("Compara Génesis 1:1 con Juan 3:16")
        )
    }

    @Test
    fun aVerseNamedTwiceIsStoredOnce() = runTest {
        assertEquals(listOf(id(JOHN, 3, 16)), read("Juan 3:16 y de nuevo Juan 3:16"))
        assertEquals(verses(JOHN, 3, 16..17), read("Juan 3:16 y también Juan 3:16-17"))
    }

    @Test
    fun aBookTheVersionLacksGivesNothing() = runTest {
        assertTrue(read("Mateo 5:3").isEmpty())
    }

    @Test
    fun aChapterOrVerseOutOfRangeGivesNothing() = runTest {
        assertTrue(read("Juan 99").isEmpty())
        assertTrue(read("Juan 3:99").isEmpty())
    }

    @Test
    fun aNumberThatIsNotAReferenceGivesNothing() = runTest {
        assertTrue(read("tengo 3 hijos").isEmpty())
        assertTrue(read("en 2024 pasó algo").isEmpty())
    }

    @Test
    fun aQuestionWithoutDigitsReadsNothingAtAll() = runTest {
        assertTrue(read("¿Qué dice Juan sobre el amor?").isEmpty())
        assertTrue(read("").isEmpty())
        assertEquals(0, fake.calls)
    }

    @Test
    fun cancellationIsNotSwallowed() = runTest {
        reading.cancelOn = ChapterRef(JOHN, 3)

        try {
            read("Juan 3:16")
            fail("expected CancellationException")
        } catch (expected: CancellationException) {
            assertEquals("cancelled", expected.message)
        }
    }

    @Test
    fun aFailingReadGivesNothingForThatRunAndTheOthersStay() = runTest {
        reading.broken.add(ChapterRef(JOHN, 3))

        assertEquals(
            listOf(id(GENESIS, 1, 1)),
            read("Juan 3:16 y Génesis 1:1")
        )
    }

    @Test
    fun aReferenceOfSixWordsIsReadAndOneOfSevenIsNot() = runTest {
        assertEquals(listOf(id(FIVE_WORD_BOOK, 2, 3)), read("Libro de la gran historia 2:3"))
        assertEquals(listOf(id(FIVE_WORD_BOOK, 2, 3)), read("Mira Libro de la gran historia 2:3"))
        assertTrue(read("Libro de la gran historia antigua 2:3").isEmpty())
    }

    @Test
    fun aNonBreakingSpaceSeparatesWordsLikeASpace() = runTest {
        assertEquals(listOf(id(JOHN, 3, 16)), read("Juan\u00A03:16"))
        assertEquals(listOf(id(JOHN, 3, 16)), read("Mira Juan\u202F3:16\u2007hoy"))
        assertEquals(verses(JOHN, 3, 16..18), read("Juan\u00A03:16\u00A0-\u00A018"))
    }

    @Test
    fun aTabOrALineBreakSeparatesWords() = runTest {
        assertEquals(listOf(id(JOHN, 3, 16)), read("Mira\tJuan\t3:16"))
        assertEquals(listOf(id(JOHN, 3, 16)), read("Mira\nJuan\r\n3:16\n"))
    }

    @Test
    fun theSameChapterIsReadOnceForTwoReferencesInIt() = runTest {
        read("Juan 3:16 y Juan 3:18 y otra vez Juan 3:16")

        assertEquals(listOf(ChapterRef(JOHN, 3)), reading.reads)
    }

    @Test
    fun aBookOfOneChapterTakesALoneNumberAsAVerse() = runTest {
        assertEquals(listOf(id(JUDE, 1, 3)), read("Judas 3"))
    }

    @Test
    fun aDotBetweenChapterAndVerseAndAnAbbreviatedBookAreRead() = runTest {
        assertEquals(listOf(id(JOHN, 3, 16)), read("Jn 3.16"))
        assertEquals(listOf(id(FIRST_CORINTHIANS, 13, 4)), read("1 Co. 13:4"))
    }

    @Test
    fun aRangeAcrossChaptersWithAColonIsRead() = runTest {
        val first = verses(GENESIS, 1, 1..VERSES) + verses(GENESIS, 2, 1..3)

        assertEquals(first.take(RetrievalLimits.MAX_NAMED_VERSES), read("Génesis 1:1-2:3"))
        assertEquals(verses(JOHN, 3, 30..30) + verses(JOHN, 4, 1..3), read("Juan 3:30-4:3"))
    }

    @Test
    fun theBookNameMayBeInCapitals() = runTest {
        assertEquals(listOf(id(JOHN, 3, 16)), read("JUAN 3:16"))
    }

    @Test
    fun aFailedChapterReadIsNotRepeatedForTheSameChapter() = runTest {
        reading.broken.add(ChapterRef(JOHN, 3))

        assertTrue(read("Juan 3:16 y Juan 3:18").isEmpty())
        assertEquals(listOf(ChapterRef(JOHN, 3)), reading.reads)
    }

    @Test
    fun theWordsOfAPassageWithoutVersesAreStillUsedUp() = runTest {
        reading.broken.add(ChapterRef(JOHN, 3))

        assertEquals(verses(JOHN, 4, 1..1), read("Juan 3:16 3:16 Juan 4:1"))
        assertEquals(listOf(ChapterRef(JOHN, 3), ChapterRef(JOHN, 4)), reading.reads)
    }

    @Test
    fun aBrokenFirstJohnPassageIsNotReadAgainAsJohn() = runTest {
        reading.broken.add(ChapterRef(FIRST_JOHN, 4))

        assertTrue(read("1 Juan 4:7").isEmpty())
        assertEquals(listOf(ChapterRef(FIRST_JOHN, 4)), reading.reads)
    }

    @Test
    fun zeroWidthSpacesSeparateWords() = runTest {
        assertEquals(listOf(id(JOHN, 3, 16)), read("Juan\u200B3:16"))
        assertEquals(listOf(id(JOHN, 3, 16)), read("\uFEFFJuan\uFEFF3:16"))
        assertEquals(listOf(id(JOHN, 3, 16)), read("Mira\u200BJuan 3:16"))
        assertEquals(listOf(id(JOHN, 3, 16)), read("Mira\uFEFFJuan 3:16"))
    }

    @Test
    fun aLongQuestionOfOutOfRangeReferencesFinishesWithNothing() = runTest {
        assertTrue(read("Juan 3:99 ".repeat(300)).isEmpty())
        assertTrue(reading.reads.isEmpty())
    }

    @Test
    fun aFailingVerseCountGivesNothingAndDoesNotCrash() = runTest {
        reading.failCounts = true

        assertTrue(read("Juan 3:16 y Génesis 1:1").isEmpty())
    }

    @Test
    fun theVerseTextOfAnotherVersionIsNeverRead() = runTest {
        assertTrue(references("Juan 3:16", "other").isEmpty())
    }

    @Test
    fun namedVersesAreStoredWithoutContextAndTheResultIsInBibleOrder() = runTest {
        val named = read("¿Qué significa Juan 3:16?")

        val sent = BuildPassages(reading)(RVG, listOf(id(GENESIS, 1, 5)), named)

        val expected = verses(GENESIS, 1, 3..7) + id(JOHN, 3, 16)
        assertEquals(expected, sent.verses.map { it.id })
        assertTrue(sent.contains(id(JOHN, 3, 16)))
        assertTrue(!sent.contains(id(JOHN, 3, 15)))
    }

    // Records today's behaviour (TASK-192 changes it): after a comma only the first run is read.
    @Test
    fun separateVersesGiveOnlyTheFirstRun() = runTest {
        assertEquals(listOf(id(JOHN, 3, 16)), read("Juan 3:16, 18-19 "))
        assertEquals(verses(JOHN, 3, 16..17), read("Juan 3:16-17, 19 ¿qué significa?"))
        assertEquals(listOf(id(FIRST_JOHN, 4, 7)), read("1 Juan 4:7, 9 "))
    }
}
