package io.github.gamug.evangeliza.domain.reading

import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GetBooksAndCountsTest {
    private val version =
        fakeVersion("rvg_2004", listOf(bookInfo(43, 21), bookInfo(1, 50)), versesPerChapter = 4)
    private val repository = FakeReadingRepository(version)

    @Test
    fun booksComeOrderedByNumber() = runTest {
        assertEquals(listOf(1, 43), GetBooks(repository)(version.info).map { it.number })
    }

    @Test
    fun countsTheChaptersOfABook() = runTest {
        assertEquals(21, GetChapterCount(repository)(version.info, 43))
    }

    @Test
    fun anAbsentBookHasNoChapterCount() = runTest {
        assertNull(GetChapterCount(repository)(version.info, 19))
    }

    @Test
    fun countsTheVersesOfAChapter() = runTest {
        assertEquals(4, GetVerseCount(repository)(version.info, ChapterRef(43, 3)))
    }
}
