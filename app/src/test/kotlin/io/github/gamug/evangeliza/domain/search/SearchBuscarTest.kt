package io.github.gamug.evangeliza.domain.search

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.core.text.WordSpan
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.domain.settings.SearchPreferences
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.RecordingAppLogger
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import io.github.gamug.evangeliza.testing.versionInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

private const val RVG = "rvg_2004"
private const val JOHN = 43
private const val PSALMS = 19
private const val JOHN_CHAPTERS = 21
private const val VERSES = 36
private const val CHAPTER_THREE = 3
private const val DEFAULT_LIMIT = 15

private class RowsExactText(var rows: List<Verse> = emptyList()) : ExactTextRepository {
    var calls = 0

    override suspend fun findVerses(
        versionCode: String,
        words: List<String>,
        limit: Int
    ): List<Verse> {
        calls++
        return rows.take(limit)
    }
}

class SearchBuscarTest {
    private val logger = RecordingAppLogger()
    private val settings = FakeSettingsRepository()
    private val reading = FakeReadingRepository(
        fakeVersion(
            RVG,
            listOf(bookInfo(PSALMS, 150, "Salmos"), bookInfo(JOHN, JOHN_CHAPTERS, "Juan")),
            VERSES
        )
    )
    private val exactText = RowsExactText()
    private val buscar = SearchBuscar(
        ResolveReference(reading, logger),
        SearchExactText(exactText),
        reading,
        SearchPreferences(settings, logger),
        logger
    )
    private val version = versionInfo(RVG)

    private fun rows(count: Int) =
        (1..count).map { Verse(VerseId(JOHN, 1, it), "Y la luz brilló $it") }

    @Test
    fun wordsGiveOneExactItemWithMarksAndTheReference() = runTest {
        exactText.rows = listOf(Verse(VerseId(JOHN, 11, 35), "Y Jesús lloró."))

        val result = buscar("Jesús lloró", version) as BuscarResult.Words

        val item = result.items.single()
        assertEquals("Juan 11:35", item.reference)
        assertEquals(VerseId(JOHN, 11, 35), item.id)
        assertTrue(item.exactMatch)
        assertEquals(listOf(WordSpan(2, 7), WordSpan(8, 13)), item.marks)
        assertEquals(version, result.version)
        assertFalse(result.cutOff)
        assertEquals(DEFAULT_LIMIT, result.limit)
    }

    @Test
    fun noMatchGivesWordsWithoutItems() = runTest {
        val result = buscar("inexistente", version) as BuscarResult.Words

        assertTrue(result.items.isEmpty())
        assertFalse(result.cutOff)
    }

    @Test
    fun theLimitFollowsTheSetting() = runTest {
        SearchPreferences(settings, logger).setMaxResults(5)
        exactText.rows = rows(6)

        val result = buscar("luz", version) as BuscarResult.Words

        assertEquals(5, result.items.size)
        assertEquals(5, result.limit)
        assertTrue(result.cutOff)
    }

    @Test
    fun moreThanThirtyTwoDistinctWordsAreTooMany() = runTest {
        val query = (1..ExactSearchLimits.MAX_QUERY_WORDS + 1).joinToString(" ") { "w$it" }

        assertEquals(BuscarResult.TooManyWords(version), buscar(query, version))
        assertEquals(0, exactText.calls)
    }

    @Test
    fun aSingleVerseReferenceOpensItAndShowsOneItemWithoutChip() = runTest {
        val result = buscar("Juan 3:16", version) as BuscarResult.Reference

        assertEquals(PassageTarget(JOHN, CHAPTER_THREE, 16), result.open)
        val item = result.items.single()
        assertEquals(VerseId(JOHN, CHAPTER_THREE, 16), item.id)
        assertEquals("Juan 3:16", item.reference)
        assertFalse(item.exactMatch)
        assertTrue(item.marks.isEmpty())
        assertFalse(result.cutOff)
        assertEquals(0, exactText.calls)
    }

    @Test
    fun aVerseRangeShowsEachVerse() = runTest {
        val result = buscar("Juan 3:16-18", version) as BuscarResult.Reference

        assertEquals(listOf(16, 17, 18), result.items.map { it.id.verse })
        assertEquals(PassageTarget(JOHN, CHAPTER_THREE, 16), result.open)
    }

    @Test
    fun aWholeChapterIsCappedAtTheLimitAndCutOff() = runTest {
        val result = buscar("Juan 3", version) as BuscarResult.Reference

        assertEquals(PassageTarget(JOHN, CHAPTER_THREE, null), result.open)
        assertEquals(DEFAULT_LIMIT, result.items.size)
        assertEquals(1, result.items.first().id.verse)
        assertTrue(result.cutOff)
        assertEquals(DEFAULT_LIMIT, result.limit)
    }

    @Test
    fun aRangeThatFitsTheLimitIsNotCutOff() = runTest {
        SearchPreferences(settings, logger).setMaxResults(5)

        val result = buscar("Juan 3:16-20", version) as BuscarResult.Reference

        assertEquals(5, result.items.size)
        assertFalse(result.cutOff)
    }

    @Test
    fun aRangeCrossesTheChapter() = runTest {
        val result = buscar("Juan 3:35-4:2", version) as BuscarResult.Reference

        assertEquals(
            listOf("Juan 3:35", "Juan 3:36", "Juan 4:1", "Juan 4:2"),
            result.items.map { it.reference }
        )
    }

    @Test
    fun aChapterRangeStartsAtTheFirstVerse() = runTest {
        val result = buscar("Juan 3-4", version) as BuscarResult.Reference

        assertEquals(PassageTarget(JOHN, CHAPTER_THREE, null), result.open)
        assertEquals(VerseId(JOHN, CHAPTER_THREE, 1), result.items.first().id)
        assertTrue(result.cutOff)
    }

    @Test
    fun aMissingChapterOrBookIsAMissingReference() = runTest {
        val beyond = JOHN_CHAPTERS + 1

        assertEquals(
            BuscarResult.MissingReference(version, PassageTarget(JOHN, beyond, null)),
            buscar("Juan $beyond", version)
        )
        assertEquals(
            BuscarResult.MissingReference(version, PassageTarget(1, 1, null)),
            buscar("Génesis 1", version)
        )
    }

    @Test
    fun aBookNameAloneIsAWordSearch() = runTest {
        exactText.rows = rows(1)

        assertTrue(buscar("Salmos", version) is BuscarResult.Words)
        assertEquals(1, exactText.calls)
    }

    @Test
    fun aFailedReadGivesFailedAndLogsOnlyTheCode() = runTest {
        reading.failWith = DomainException(ErrorCode.STORAGE, "texto inventado del error")

        assertEquals(BuscarResult.Failed(version), buscar("luz", version))
        assertEquals(BuscarResult.Failed(version), buscar("Juan 3:16", version))

        val failures = logger.calls.filter { it.message == "the search failed" }
        assertTrue(failures.isNotEmpty())
        assertTrue(failures.all { it.level == LogLevel.WARN })
        assertTrue(failures.all { it.fields == mapOf("code" to ErrorCode.STORAGE.name) })
    }

    @Test
    fun aBlankQueryThrows() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { buscar("   ", version) }
        }
    }

    @Test
    fun cancellationIsNotSwallowed() {
        val cancelling = object : ExactTextRepository {
            override suspend fun findVerses(
                versionCode: String,
                words: List<String>,
                limit: Int
            ): List<Verse> = throw CancellationException("cancelled")
        }
        val search = SearchBuscar(
            ResolveReference(reading, logger),
            SearchExactText(cancelling),
            reading,
            SearchPreferences(settings, logger),
            logger
        )

        assertThrows(CancellationException::class.java) {
            runBlocking { search("luz", version) }
        }
    }
}
