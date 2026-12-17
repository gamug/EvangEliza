package io.github.gamug.evangeliza.domain.versions

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.ReadingPlace
import io.github.gamug.evangeliza.domain.reading.ReadingProgress
import io.github.gamug.evangeliza.testing.FakeReadingProgressRepository
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.RecordingLogSink
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReadingMovesTest {
    private val old = fakeVersion("rvg_2004", listOf(bookInfo(1, 3), bookInfo(43, 21)))
    private val nt = fakeVersion("rv_1858", listOf(bookInfo(40, 4), bookInfo(43, 21)))
    private val repository = FakeReadingRepository(old, nt)
    private val progressRepository = FakeReadingProgressRepository()
    private val progress = ReadingProgress(progressRepository, RedactingLogger(RecordingLogSink()))
    private val moves = ReadingMoves(repository, progress)

    private fun saved(book: Int, chapter: Int) {
        progressRepository.position = ReadingPlace("rvg_2004", ChapterRef(book, chapter), 2)
    }

    private fun moves() = runBlocking { moves(nt.info) }

    @Test
    fun noSavedPlaceMovesNothing() {
        assertFalse(moves())
    }

    @Test
    fun aSavedPlaceTheVersionLacksMoves() {
        saved(book = 1, chapter = 2)

        assertTrue(moves())
    }

    @Test
    fun aChapterTheVersionLacksMoves() {
        saved(book = 43, chapter = 22)

        assertTrue(moves())
    }

    @Test
    fun aSavedPlaceTheVersionHoldsStays() {
        saved(book = 43, chapter = 3)

        assertFalse(moves())
    }

    @Test
    fun aFailedPositionReadMovesNothing() {
        saved(book = 1, chapter = 2)
        progressRepository.failReads = true

        assertFalse(moves())
    }

    @Test
    fun aFailedChapterCheckMovesToTheFirstChapter() {
        saved(book = 43, chapter = 3)
        repository.failWith = DomainException(ErrorCode.TIMEOUT, "slow")

        assertTrue(moves())
    }
}
