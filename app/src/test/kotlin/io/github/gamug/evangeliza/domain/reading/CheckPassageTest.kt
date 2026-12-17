package io.github.gamug.evangeliza.domain.reading

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import io.github.gamug.evangeliza.testing.versionInfo
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class CheckPassageTest {
    private val matthew = bookInfo(40, 28, "Mateo")
    private val john = bookInfo(43, 21, "Juan")
    private val full = fakeVersion("rvg_2004", listOf(bookInfo(19, 150, "Salmos"), john))
    private val newTestament = fakeVersion("rv_1858", listOf(matthew, john))
    private val repository = FakeReadingRepository(full, newTestament)

    @Test
    fun aChapterIsAvailableWithoutAVerse() {
        assertEquals(PassageAvailability.Available(ChapterRef(43, 3), null), check(43, 3, null))
    }

    @Test
    fun anExistingVerseIsKept() {
        assertEquals(PassageAvailability.Available(ChapterRef(43, 3), 3), check(43, 3, 3))
    }

    @Test
    fun aVerseOutsideTheChapterIsDropped() {
        val wholeChapter = PassageAvailability.Available(ChapterRef(43, 3), null)

        assertEquals(wholeChapter, check(43, 3, 99))
        assertEquals(wholeChapter, check(43, 3, 0))
    }

    @Test
    fun aMissingBookIsNamedFromAnotherVersion() {
        val result = check(19, 23, null, versionInfo("rv_1858"))

        assertEquals(
            PassageAvailability.BookMissing(19, "Salmos", 23, listOf(matthew, john)),
            result
        )
    }

    @Test
    fun aMissingBookThatNoVersionHasHasNoName() {
        val result = check(1, 1, null, versionInfo("rv_1858"))

        assertNull((result as PassageAvailability.BookMissing).requestedBookName)
    }

    @Test
    fun aChapterPastTheEndOfTheBookIsMissing() {
        assertEquals(PassageAvailability.ChapterMissing(john, 22), check(43, 22, 1))
    }

    @Test
    fun numbersOutOfRangeAreValidationFailures() {
        listOf(43 to 0, 67 to 1).forEach { (book, chapter) ->
            val error = assertThrows(DomainException::class.java) { check(book, chapter, null) }
            assertEquals(ErrorCode.VALIDATION, error.code)
        }
    }

    private fun check(
        book: Int,
        chapter: Int,
        verse: Int?,
        version: VersionInfo = full.info
    ): PassageAvailability = runBlocking {
        CheckPassage(repository)(version, book, chapter, verse)
    }
}
