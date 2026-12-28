package io.github.gamug.evangeliza.domain.charlar

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.reading.BookInfo
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.ReadingRepository
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.reading.VersionInfo
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

private const val VERSION = "rvg_2004"
private const val SHORT_CHAPTER = 10
private const val LONG_CHAPTER = 200
private const val BIG_TEXT = 1000

/** Test helper: chapters held in memory; [broken] chapters throw, and every request is recorded. */
private class MapReading(private val chapters: Map<ChapterRef, List<Verse>>) : ReadingRepository {
    val broken = mutableSetOf<ChapterRef>()
    var cancelOn: ChapterRef? = null
    val requested = mutableListOf<Pair<String, ChapterRef>>()

    override suspend fun verses(versionCode: String, ref: ChapterRef): List<Verse> {
        requested.add(versionCode to ref)
        if (ref == cancelOn) throw CancellationException("cancelled")
        if (ref in broken) throw DomainException(ErrorCode.STORAGE, "cannot read")
        return if (versionCode == VERSION) chapters[ref].orEmpty() else emptyList()
    }

    override suspend fun versions(): List<VersionInfo> = emptyList()

    override suspend fun books(versionCode: String): List<BookInfo> = emptyList()

    override suspend fun verseCount(versionCode: String, ref: ChapterRef): Int = 0

    override suspend fun verseTexts(
        versionCode: String,
        ids: Collection<VerseId>
    ): Map<VerseId, String> = emptyMap()
}

private fun id(book: Int, chapter: Int, verse: Int) = VerseId(book, chapter, verse)

private fun chapterOf(book: Int, chapter: Int, count: Int, text: (Int) -> String = { "t$it" }) =
    ChapterRef(book, chapter) to (1..count).map { Verse(id(book, chapter, it), text(it)) }

class BuildPassagesTest {
    private val reading = MapReading(
        mapOf(
            chapterOf(1, 1, SHORT_CHAPTER),
            chapterOf(1, 2, SHORT_CHAPTER),
            chapterOf(1, 3, LONG_CHAPTER),
            chapterOf(2, 1, 30) { "x".repeat(BIG_TEXT) }
        )
    )
    private val build = BuildPassages(reading)

    private suspend fun ids(ranked: List<VerseId>, named: List<VerseId> = emptyList()) =
        build(VERSION, ranked, named).verses.map { it.id }

    private fun chapter1(vararg verses: Int) = verses.map { id(1, 1, it) }

    @Test
    fun aFoundVerseBringsTwoNeighboursOnEachSide() = runTest {
        assertEquals(chapter1(3, 4, 5, 6, 7), ids(chapter1(5)))
    }

    @Test
    fun theTextIsVerbatimAndTheVersionIsKept() = runTest {
        val sent = build(VERSION, chapter1(5))

        assertEquals(VERSION, sent.versionCode)
        assertEquals("t5", sent.textOf(id(1, 1, 5)))
        assertEquals("t3", sent.textOf(id(1, 1, 3)))
        assertEquals(setOf(VERSION), reading.requested.map { it.first }.toSet())
    }

    @Test
    fun theWindowIsClippedAtTheStartAndEndOfTheChapter() = runTest {
        assertEquals(chapter1(1, 2, 3), ids(chapter1(1)))
        assertEquals(chapter1(8, 9, 10), ids(chapter1(10)))
    }

    @Test
    fun neighboursNeverComeFromAnotherChapter() = runTest {
        assertEquals(chapter1(8, 9, 10), ids(chapter1(10)))
        assertEquals(listOf(1, 2, 3).map { id(1, 2, it) }, ids(listOf(id(1, 2, 1))))
    }

    @Test
    fun overlappingWindowsStoreEachVerseOnce() = runTest {
        val result = ids(chapter1(5, 6, 5))

        assertEquals(chapter1(3, 4, 5, 6, 7, 8), result)
        assertEquals(result.distinct(), result)
    }

    @Test
    fun onlyTheFirstTwentyFoundVersesAreKept() = runTest {
        val ranked = (0 until 25).map { id(1, 3, 3 + 5 * it) }

        val result = ids(ranked)

        assertEquals((1..100).map { id(1, 3, it) }, result)
    }

    @Test
    fun aFoundVerseOfAnotherBookThatTheVersionLacksTakesNoSlot() = runTest {
        val missing = (1..25).map { id(5, 1, it) }

        assertEquals(chapter1(3, 4, 5, 6, 7), ids(missing + chapter1(5)))
    }

    @Test
    fun addingStopsBeforeTheFirstWindowThatWouldPassTheCharacterLimit() = runTest {
        val ranked = listOf(3, 10, 17, 24).map { id(2, 1, it) }

        val result = ids(ranked)

        // One line is 1,011 characters for verses 1 to 9 and 1,012 from verse 10 (tag, space, 1,000, line break).
        // Windows 1-5, 8-12 and 15-19 come to 5,055 + 5,058 + 5,060 = 15,173; the next 5,060 would pass 18,000.
        val expected = (1..5) + (8..12) + (15..19)
        assertEquals(expected.map { id(2, 1, it) }, result)
        assertTrue(result.size * (BIG_TEXT + 10) <= RetrievalLimits.MAX_CHARACTERS)
    }

    @Test
    fun aSmallerWindowAfterTheCutDoesNotGetIn() = runTest {
        val ranked = listOf(3, 10, 17, 24).map { id(2, 1, it) } + id(1, 1, 5)

        val result = ids(ranked)

        assertEquals(((1..5) + (8..12) + (15..19)).map { id(2, 1, it) }, result)
    }

    @Test
    fun namedVersesComeFirstWithoutContextAndKeepTheirPlaceInTheBudget() = runTest {
        val named = listOf(id(2, 1, 30))
        val ranked = listOf(3, 10, 17, 24).map { id(2, 1, it) }

        val result = ids(ranked, named)

        // 1,012 for the named verse, then 5,055 + 5,058 + 5,060 = 16,185; the next window of 5,060 would pass 18,000.
        val expected = (1..5) + (8..12) + (15..19) + 30
        assertEquals(expected.map { id(2, 1, it) }, result)
    }

    @Test
    fun aNamedVerseGetsNoNeighboursAndIsStoredOnceWhenAlsoFound() = runTest {
        assertEquals(chapter1(5, 7, 8, 9, 10), ids(chapter1(9), chapter1(5)))
        assertEquals(chapter1(3, 4, 5, 6, 7), ids(chapter1(5), chapter1(5)))
    }

    @Test
    fun onlyTheFirstTwentyNamedVersesAreKept() = runTest {
        val named = (1..25).map { id(1, 3, it) }

        assertEquals(named.take(RetrievalLimits.MAX_NAMED_VERSES), ids(emptyList(), named))
    }

    @Test
    fun theResultIsInBibleOrderWhateverTheRank() = runTest {
        val ranked = listOf(id(2, 1, 3), id(1, 2, 5), id(1, 1, 8))

        val result = ids(ranked)

        assertEquals(result.sorted(), result)
        assertEquals(id(1, 1, 6), result.first())
        assertEquals(id(2, 1, 5), result.last())
    }

    @Test
    fun aVersionWithoutTheBookGivesNoVerses() = runTest {
        val sent = build(VERSION, listOf(id(5, 1, 1)), listOf(id(6, 1, 1)))

        assertTrue(sent.verses.isEmpty())
        assertEquals(VERSION, sent.versionCode)
    }

    @Test
    fun anotherVersionCodeFindsNothingInTheOthersChapters() = runTest {
        assertTrue(build("other", chapter1(5)).verses.isEmpty())
    }

    @Test
    fun anUnreadableChapterGivesNoVersesAndTheOthersStay() = runTest {
        reading.broken.add(ChapterRef(1, 1))

        assertEquals(listOf(1, 2, 3).map { id(1, 2, it) }, ids(chapter1(5) + id(1, 2, 1)))
    }

    @Test
    fun aVerseTheChapterLacksIsSkippedAndTheWindowShrinks() = runTest {
        val gap = MapReading(
            mapOf(ChapterRef(1, 1) to listOf(1, 2, 4, 5, 6).map { Verse(id(1, 1, it), "t$it") })
        )

        // Verse 3 is not in the chapter, so asking for it takes no slot; verse 2 brings 1, 2 and 4 (not 5, 6).
        val result = BuildPassages(gap)(VERSION, chapter1(3, 2)).verses.map { it.id }

        assertEquals(chapter1(1, 2, 4), result)
    }

    @Test
    fun cancellationIsNotSwallowed() = runTest {
        reading.cancelOn = ChapterRef(1, 1)

        try {
            build(VERSION, chapter1(5))
            fail("expected CancellationException")
        } catch (expected: CancellationException) {
            assertEquals("cancelled", expected.message)
        }
    }

    @Test
    fun namedVersesDoNotTakeSlotsFromTheTwentyFoundOnes() = runTest {
        val named = (1..5).map { id(1, 2, it) } + id(1, 2, 9)
        val ranked = listOf(id(1, 2, 9)) + (0 until 24).map { id(1, 3, 3 + 5 * it) }

        val result = ids(ranked, named)

        // Chapter 2: the five named verses and the window 7 to 10 of the found verse 9 (also named, stored once).
        // Chapter 3: the 19 other found verses with their context, verses 1 to 95.
        val expected = (1..5).map { id(1, 2, it) } + (7..10).map { id(1, 2, it) } +
            (1..95).map { id(1, 3, it) }
        assertEquals(expected, result)
    }

    @Test
    fun nothingRankedGivesNothing() = runTest {
        assertTrue(ids(emptyList()).isEmpty())
    }
}
