package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.testing.FakeAnnotationRepositories
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.FakeVersion
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.versionInfo
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

private const val ACTIVE = "rvg_2004"
private const val OTHER = "rv_1909"

class GetAnnotationListTest {
    private val fake = FakeAnnotationRepositories()

    private val active = FakeVersion(
        versionInfo(ACTIVE),
        listOf(bookInfo(1, chapterCount = 1, name = "Libro activo")),
        mapOf(REF to TEXTS.map { (verse, text) -> Verse(verseId(verse), text) })
    )

    private val other = FakeVersion(
        versionInfo(OTHER),
        listOf(
            bookInfo(1, chapterCount = 1, name = "Libro otro"),
            bookInfo(2, chapterCount = 1, name = "Libro lejano")
        ),
        emptyMap()
    )

    private val reading = FakeReadingRepository(active, other)

    private suspend fun list() =
        GetAnnotationList(ListAnnotations(fake.bookmarks, fake.notes, reading), reading)(
            versionInfo(ACTIVE)
        )

    @Test
    fun namesComeFromTheActiveVersion() = runTest {
        fake.storedBookmarks = listOf(StoredBookmark(verseId(1), createdAt = 1))

        val item = list().single()

        assertEquals("Libro activo", item.bookName)
        assertTrue(item.available)
    }

    @Test
    fun aBookMissingInTheVersionTakesItsNameElsewhereAndIsNotAvailable() = runTest {
        fake.storedBookmarks = listOf(StoredBookmark(VerseId(2, 1, 1), createdAt = 1))

        val item = list().single()

        assertEquals("Libro lejano", item.bookName)
        assertFalse(item.available)
        assertEquals(Snippet.NotInVersion, item.entry.snippet)
    }

    @Test
    fun aNoteInAMissingBookIsNotAvailable() = runTest {
        val far = VerseRange(VerseId(2, 1, 1), VerseId(2, 1, 2))
        fake.listedNotes = listOf(NoteListing(1, far, "Nota inventada", updatedAt = 3))

        val item = list().single()

        assertFalse(item.available)
        assertEquals(1L, item.entry.noteId)
        assertEquals("Libro lejano", item.bookName)
    }

    @Test
    fun aChapterBeyondTheVersionIsNotAvailable() = runTest {
        fake.storedBookmarks = listOf(StoredBookmark(VerseId(1, 5, 1), createdAt = 1))

        val item = list().single()

        assertEquals("Libro activo", item.bookName)
        assertFalse(item.available)
    }

    @Test
    fun orderIsKeptFromListAnnotations() = runTest {
        fake.storedBookmarks = listOf(
            StoredBookmark(verseId(1), createdAt = 10),
            StoredBookmark(verseId(2), createdAt = 30),
            StoredBookmark(verseId(3), createdAt = 20)
        )

        val order = list().map { it.entry.verses.first.verse }

        assertEquals(listOf(2, 3, 1), order)
    }

    @Test
    fun noStoredVersionHasTheBookMeansNoName() = runTest {
        fake.storedBookmarks = listOf(StoredBookmark(VerseId(9, 1, 1), createdAt = 1))

        assertEquals(null, list().single().bookName)
    }
}
