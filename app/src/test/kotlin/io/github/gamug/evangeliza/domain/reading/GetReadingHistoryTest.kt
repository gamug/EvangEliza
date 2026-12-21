package io.github.gamug.evangeliza.domain.reading

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.testing.FakeReadingProgressRepository
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.FakeVersion
import io.github.gamug.evangeliza.testing.RecordingLogSink
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class GetReadingHistoryTest {
    private var clock = 1_000L
    private val progressRepository = FakeReadingProgressRepository()
    private val progress = ReadingProgress(
        progressRepository,
        RedactingLogger(RecordingLogSink())
    ) { clock++ }

    private val newTestament = fakeVersion(
        "rv_1858",
        listOf(bookInfo(40, chapterCount = 3, name = "Mateo"))
    )
    private val whole = fakeVersion(
        "rvg_2004",
        listOf(bookInfo(1, chapterCount = 2, name = "Génesis"), bookInfo(40, chapterCount = 3))
    )

    private fun history(
        active: FakeVersion,
        repository: FakeReadingRepository = FakeReadingRepository(whole, newTestament)
    ) = runBlocking { GetReadingHistory(repository, progress)(active.info) }

    private fun visit(code: String, book: Int, chapter: Int, verse: Int? = null) = runBlocking {
        progress.record(ReadingPlace(code, ChapterRef(book, chapter), verse))
    }

    @Test
    fun givesTheNewestFirstWithTheTextOfTheFirstVerse() {
        visit("rvg_2004", 1, 1)
        visit("rvg_2004", 40, 2)

        val entries = history(whole)

        assertEquals(listOf(ChapterRef(40, 2), ChapterRef(1, 1)), entries.map { it.ref })
        assertEquals(listOf("Libro 40", "Génesis"), entries.map { it.bookName })
        assertEquals(listOf("Frase inventada 1", "Frase inventada 1"), entries.map { it.snippet })
        assertEquals(listOf(1_001L, 1_000L), entries.map { it.visitedAt })
    }

    @Test
    fun aVerseGivesItsOwnText() {
        visit("rvg_2004", 40, 2, verse = 3)

        assertEquals("Frase inventada 3", history(whole).single().snippet)
        assertEquals(3, history(whole).single().verse)
    }

    @Test
    fun aVerseTheVersionLacksFallsBackToTheFirstVerse() {
        visit("rvg_2004", 40, 2, verse = 9)

        assertEquals("Frase inventada 1", history(whole).single().snippet)
    }

    @Test
    fun aBookTheVersionLacksHasNoSnippetAndTheNameOfAnotherVersion() {
        visit("rvg_2004", 1, 1)

        val entry = history(newTestament).single()

        assertNull(entry.snippet)
        assertEquals("Génesis", entry.bookName)
    }

    @Test
    fun aChapterBeyondTheBookHasNoSnippetButKeepsTheBookName() {
        visit("rvg_2004", 40, 3)
        visit("rvg_2004", 1, 2)

        val short = fakeVersion("rv_1858", listOf(bookInfo(1, chapterCount = 1, name = "Génesis")))
        val entries = history(short, FakeReadingRepository(whole, short))

        assertEquals(listOf(null, null), entries.map { it.snippet })
        assertEquals(listOf("Génesis", "Libro 40"), entries.map { it.bookName })
    }

    @Test
    fun aBookNoStoredVersionHasHasNoName() {
        visit("rvg_2004", 19, 23)

        val entry = history(whole).single()

        assertNull(entry.bookName)
        assertNull(entry.snippet)
    }

    @Test
    fun asksForTheTextsInOneCall() {
        visit("rvg_2004", 1, 1)
        visit("rvg_2004", 40, 1)
        val repository = FakeReadingRepository(whole)
        val before = repository.calls

        history(whole, repository)

        // The books and one verseTexts; no read for each entry.
        assertEquals(2, repository.calls - before)
    }

    @Test
    fun anEmptyHistoryIsEmpty() {
        assertEquals(emptyList<HistoryEntry>(), history(whole))
    }

    @Test
    fun aFailedReadIsThrown() {
        progressRepository.failReads = true

        val failure = assertThrows(DomainException::class.java) { history(whole) }

        assertEquals(ErrorCode.STORAGE, failure.code)
    }
}
