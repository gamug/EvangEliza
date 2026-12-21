package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.testing.FakeAnnotationRepositories
import io.github.gamug.evangeliza.testing.RecordingLogSink
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookmarksTest {
    private val sink = RecordingLogSink()
    private val fake = FakeAnnotationRepositories()
    private val bookmarks =
        Bookmarks(fake.bookmarks, AnnotationWrites(RedactingLogger(sink)) { 7L })

    @Test
    fun addStoresTheVersesWithTheTime() = runTest {
        val ids = listOf(verseId(1), verseId(3))

        assertEquals(SaveResult.Saved(Unit), bookmarks.add(ids))

        assertEquals(listOf(ids to 7L), fake.addedBookmarks)
    }

    @Test
    fun noVersesIsRejectedWithoutAWrite() = runTest {
        assertEquals(SaveResult.SaveFailed(ErrorCode.VALIDATION), bookmarks.add(emptyList()))

        assertEquals(0, fake.calls)
    }

    @Test
    fun aFailureIsReturnedAndLoggedWithoutVerseIds() = runTest {
        fake.failWith = DomainException(ErrorCode.STORAGE_FULL, "injected")

        val result = bookmarks.add(listOf(verseId(1)))

        assertEquals(SaveResult.SaveFailed(ErrorCode.STORAGE_FULL), result)
        val text = sink.entries.single().text
        assertTrue(text.contains("operation=add_bookmarks"))
        assertTrue(text.contains("code=STORAGE_FULL"))
        assertTrue(text.contains("ids=1"))
        assertFalse(text.contains(verseId(1).toString()))
    }

    @Test
    fun removeDeletesTheGivenVerses() = runTest {
        val result = bookmarks.remove(listOf(verseId(1), verseId(2)))

        assertEquals(SaveResult.Saved(Unit), result)
        assertEquals(listOf(listOf(verseId(1), verseId(2))), fake.removedBookmarks)
    }

    @Test
    fun removingNothingIsRejectedAndAFailureIsReturned() = runTest {
        assertEquals(SaveResult.SaveFailed(ErrorCode.VALIDATION), bookmarks.remove(emptyList()))
        assertEquals(0, fake.calls)
        fake.failWith = DomainException(ErrorCode.STORAGE, "injected")

        assertEquals(
            SaveResult.SaveFailed(ErrorCode.STORAGE),
            bookmarks.remove(listOf(verseId(1)))
        )
    }
}
