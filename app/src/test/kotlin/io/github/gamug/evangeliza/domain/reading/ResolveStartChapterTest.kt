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
import org.junit.Test

class ResolveStartChapterTest {
    private val fake = fakeVersion(
        "rvg_2004",
        listOf(bookInfo(1, chapterCount = 50), bookInfo(19, chapterCount = 150))
    )
    private val repository = FakeReadingRepository(fake)
    private val progressRepository = FakeReadingProgressRepository()
    private val progress = ReadingProgress(progressRepository, RedactingLogger(RecordingLogSink()))
    private val resolve = ResolveStartChapter(repository, progress)

    private fun start() = runBlocking { resolve(fake.info) }

    private fun saved(book: Int, chapter: Int) {
        progressRepository.position = ReadingPlace("rvg_2004", ChapterRef(book, chapter), null)
    }

    @Test
    fun opensTheSavedChapterWhenTheVersionHasIt() {
        saved(book = 19, chapter = 23)

        assertEquals(ChapterRef(19, 23), start())
    }

    @Test
    fun opensChapterOneOfTheFirstBookWithoutAPosition() {
        assertEquals(ChapterRef(1, 1), start())
    }

    @Test
    fun aMissingBookFallsBackToTheFirstChapter() {
        saved(book = 43, chapter = 3)

        assertEquals(ChapterRef(1, 1), start())
    }

    @Test
    fun aChapterBeyondTheBookFallsBackToTheFirstChapter() {
        saved(book = 1, chapter = 51)

        assertEquals(ChapterRef(1, 1), start())
    }

    @Test
    fun aFailedPositionReadFallsBackToTheFirstChapter() {
        saved(book = 19, chapter = 23)
        progressRepository.failReads = true

        assertEquals(ChapterRef(1, 1), start())
    }

    @Test
    fun aFailedChapterCheckFallsBackToTheFirstChapter() {
        saved(book = 19, chapter = 23)
        repository.failWith = DomainException(ErrorCode.TIMEOUT, "slow")

        assertEquals(ChapterRef(1, 1), start())
    }

    private val nt = fakeVersion(
        "rv_1858",
        listOf(bookInfo(40, chapterCount = 28), bookInfo(43, chapterCount = 21))
    )
    private val ntRepository = FakeReadingRepository(fake, nt)
    private val ntResolve = ResolveStartChapter(ntRepository, progress)

    private fun keep(version: FakeVersion, book: Int, chapter: Int, verse: Int?) = runBlocking {
        ntResolve.keep(version.info, ReadingPlace("rvg_2004", ChapterRef(book, chapter), verse))
    }

    @Test
    fun keepsTheSameChapterAndVerse() {
        assertEquals(PassageAvailability.Available(ChapterRef(43, 3), 2), keep(nt, 43, 3, 2))
    }

    @Test
    fun aVerseTheChapterLacksBecomesNull() {
        assertEquals(PassageAvailability.Available(ChapterRef(43, 3), null), keep(nt, 43, 3, 99))
    }

    @Test
    fun aMissingBookGivesTheFirstChapterOfTheFirstBook() {
        assertEquals(PassageAvailability.Available(ChapterRef(40, 1), null), keep(nt, 19, 23, 1))
    }

    @Test
    fun aMissingChapterGivesTheFirstChapterOfTheFirstBook() {
        assertEquals(PassageAvailability.Available(ChapterRef(40, 1), null), keep(nt, 43, 22, null))
    }

    @Test
    fun aFailedReadGivesTheFirstChapterOfTheFirstBook() {
        ntRepository.failWith = DomainException(ErrorCode.TIMEOUT, "slow")

        assertEquals(PassageAvailability.Available(ChapterRef(40, 1), null), keep(nt, 43, 3, 2))
    }
}
