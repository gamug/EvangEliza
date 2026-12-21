package io.github.gamug.evangeliza.domain.reading

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.testing.FakeReadingProgressRepository
import io.github.gamug.evangeliza.testing.RecordingLogSink
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingProgressTest {
    private val repository = FakeReadingProgressRepository()
    private val sink = RecordingLogSink()
    private var clock = 1_000L
    private val progress = ReadingProgress(repository, RedactingLogger(sink)) { clock }

    private fun place(chapter: Int, verse: Int? = null) =
        ReadingPlace("rvg_2004", ChapterRef(1, chapter), verse)

    @Test
    fun recordSavesThePlaceWithTheCurrentTime() = runBlocking {
        progress.record(place(3, verse = 2))
        clock = 2_000L
        progress.record(place(4))

        assertEquals(
            listOf(ReadingVisit(place(3, 2), 1_000L), ReadingVisit(place(4), 2_000L)),
            repository.recorded
        )
        assertEquals(place(4), progress.lastPosition())
    }

    @Test
    fun theHistoryIsNewestFirstAndKeepsOneEntryPerChapter() = runBlocking {
        progress.record(place(1))
        clock = 2_000L
        progress.record(place(2))
        clock = 3_000L
        progress.record(place(1))

        assertEquals(listOf(place(1), place(2)), progress.history().map { it.place })
    }

    @Test
    fun theHistoryKeepsAtMostOneHundredEntries() = runBlocking {
        for (chapter in 1..HISTORY_LIMIT + 1) {
            clock++
            progress.record(place(chapter))
        }

        val history = progress.history()

        assertEquals(HISTORY_LIMIT, history.size)
        assertEquals(HISTORY_LIMIT + 1, history.first().place.ref.chapter)
        assertEquals(2, history.last().place.ref.chapter)
    }

    @Test
    fun aFailedWriteIsLoggedByCodeAndNeverThrown() = runBlocking {
        repository.failWrites = true

        progress.record(place(1, verse = 5))

        val entry = sink.entries.single()
        assertEquals(LogLevel.WARN, entry.level)
        assertTrue(entry.text.contains("STORAGE"))
        assertNull(repository.position)
    }

    @Test
    fun aFailedReadGivesNoPositionAndIsLogged() = runBlocking {
        repository.position = place(2)
        repository.failReads = true

        assertNull(progress.lastPosition())
        assertEquals(LogLevel.WARN, sink.entries.single().level)
        assertTrue(sink.entries.single().text.contains("STORAGE"))
    }

    @Test
    fun aFailedHistoryReadIsThrown() {
        repository.failReads = true

        assertThrows(DomainException::class.java) { runBlocking { progress.history() } }
    }
}
