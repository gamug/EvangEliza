package io.github.gamug.evangeliza.domain.reading

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import io.github.gamug.evangeliza.testing.versionInfo
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class GetChapterTest {
    private val full = fakeVersion(
        "rvg_2004",
        listOf(bookInfo(1, 50), bookInfo(2, 40), bookInfo(31, 1), bookInfo(66, 22))
    )
    private val newTestament = fakeVersion("rv_1858", listOf(bookInfo(40, 28)))

    // Chapter 2 of this version has no verses although the book declares it.
    private val gap = fakeVersion("rv_1909", listOf(bookInfo(1, 2))).let {
        it.copy(verses = it.verses - ChapterRef(1, 2))
    }
    private val getChapter = GetChapter(FakeReadingRepository(full, newTestament, gap))

    @Test
    fun returnsTheBookAndTheVersesInOrder() {
        val chapter = chapter(1, 2)

        assertEquals(full.info, chapter.version)
        assertEquals(bookInfo(1, 50), chapter.book)
        assertEquals(2, chapter.number)
        assertEquals(listOf(1, 2, 3), chapter.verses.map { it.id.verse })
        assertTrue(chapter.hasPrevious)
        assertTrue(chapter.hasNext)
    }

    @Test
    fun theFirstChapterHasNoPrevious() {
        val chapter = chapter(1, 1)

        assertFalse(chapter.hasPrevious)
        assertTrue(chapter.hasNext)
    }

    @Test
    fun theLastChapterOfABookHasNoNext() {
        val chapter = chapter(1, 50)

        assertTrue(chapter.hasPrevious)
        assertFalse(chapter.hasNext)
    }

    @Test
    fun aOneChapterBookHasNeither() {
        val chapter = chapter(31, 1)

        assertFalse(chapter.hasPrevious)
        assertFalse(chapter.hasNext)
    }

    @Test
    fun theFirstBookOfAPartialVersionHasNoPrevious() {
        val chapter = chapter(40, 1, versionInfo("rv_1858"))

        assertFalse(chapter.hasPrevious)
    }

    @Test
    fun theLastChapterOfTheBibleHasNoNext() {
        assertFalse(chapter(66, 22).hasNext)
    }

    @Test
    fun anAbsentBookIsAValidationFailure() {
        assertValidation { chapter(19, 23) }
    }

    @Test
    fun anAbsentChapterIsAValidationFailure() {
        assertValidation { chapter(1, 51) }
    }

    @Test
    fun anEmptyChapterIsAValidationFailure() {
        assertValidation { chapter(1, 2, versionInfo("rv_1909")) }
    }

    private fun assertValidation(block: () -> Unit) {
        val failure = assertThrows(DomainException::class.java) { block() }

        assertEquals(ErrorCode.VALIDATION, failure.code)
    }

    private fun chapter(book: Int, chapter: Int, version: VersionInfo = full.info): Chapter =
        runBlocking { getChapter(version, ChapterRef(book, chapter)) }
}
