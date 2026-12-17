package io.github.gamug.evangeliza.domain.reading

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.settings.ActiveVersion
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.FakeSettingsRepository
import io.github.gamug.evangeliza.testing.FakeVersion
import io.github.gamug.evangeliza.testing.RecordingLogSink
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import io.github.gamug.evangeliza.testing.versionInfo
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class GetPreviewPassageTest {
    private fun getPreview(repository: FakeReadingRepository) = GetPreviewPassage(
        repository,
        ResolveReadingVersion(
            repository,
            ActiveVersion(FakeSettingsRepository(), RedactingLogger(RecordingLogSink()))
        )
    )

    @Test
    fun showsTheFirstTwoVersesOfChapterOneOfTheFirstBook() = runTest {
        val repository = FakeReadingRepository(
            fakeVersion("rvg_2004", listOf(bookInfo(1, 3, "Alfa"), bookInfo(2, 2, "Beta")), 5)
        )

        val preview = getPreview(repository)()

        assertEquals(listOf(1, 2), preview.verses.map { it.id.verse })
        assertEquals(setOf(1), preview.verses.map { it.id.book }.toSet())
        assertEquals("Alfa 1:1-2", preview.reference)
        assertEquals(versionInfo("rvg_2004").name, preview.versionName)
    }

    @Test
    fun aOneVerseChapterGivesAOneVerseReference() = runTest {
        val repository = FakeReadingRepository(
            fakeVersion("rvg_2004", listOf(bookInfo(1, 1, "Alfa")), versesPerChapter = 1)
        )

        val preview = getPreview(repository)()

        assertEquals(1, preview.verses.size)
        assertEquals("Alfa 1:1", preview.reference)
    }

    @Test
    fun aVersionWithoutTheFirstCanonBookUsesItsFirstBook() = runTest {
        val repository = FakeReadingRepository(
            fakeVersion("rvg_2004", listOf(bookInfo(40, 2, "Gamma"), bookInfo(41, 2, "Delta")))
        )

        val preview = getPreview(repository)()

        assertEquals("Gamma 1:1-2", preview.reference)
        assertEquals(40, preview.verses.first().id.book)
    }

    @Test
    fun aChapterWithoutTextIsAValidationFailure() = runTest {
        val empty = FakeVersion(
            info = versionInfo("rvg_2004"),
            books = listOf(bookInfo(1, 1, "Alfa")),
            verses = mapOf(ChapterRef(1, 1) to emptyList<Verse>())
        )

        val failure = assertThrows(DomainException::class.java) {
            kotlinx.coroutines.runBlocking { getPreview(FakeReadingRepository(empty))() }
        }

        assertEquals(ErrorCode.VALIDATION, failure.code)
    }

    @Test
    fun aFailingRepositoryFailsTheCall() = runTest {
        val repository = FakeReadingRepository(fakeVersion("rvg_2004", listOf(bookInfo(1, 1))))
        repository.failWith = DomainException(ErrorCode.STORAGE, "read failed")

        val failure = assertThrows(DomainException::class.java) {
            kotlinx.coroutines.runBlocking { getPreview(repository)() }
        }

        assertEquals(ErrorCode.STORAGE, failure.code)
    }

    @Test
    fun theVerseIdsAreThoseOfTheChapter() = runTest {
        val repository = FakeReadingRepository(fakeVersion("rvg_2004", listOf(bookInfo(1, 1))))

        val preview = getPreview(repository)()

        assertEquals(VerseId(1, 1, 1), preview.verses.first().id)
    }
}
