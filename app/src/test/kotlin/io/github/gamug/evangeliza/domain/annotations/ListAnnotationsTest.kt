package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.core.bible.VerseId
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.testing.FakeAnnotationRepositories
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.FakeVersion
import io.github.gamug.evangeliza.testing.versionInfo
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

private const val VERSION = "rvg_2004"

class ListAnnotationsTest {
    private val fake = FakeAnnotationRepositories()

    private fun reading(texts: Map<Int, String> = TEXTS) = FakeReadingRepository(
        FakeVersion(
            versionInfo(VERSION),
            emptyList(),
            mapOf(REF to texts.map { (verse, text) -> Verse(verseId(verse), text) })
        )
    )

    private fun list(reading: FakeReadingRepository = reading()) =
        ListAnnotations(fake.bookmarks, fake.notes, reading)

    @Test
    fun aBookmarkSharesTheRowOfANoteOnlyOnExactlyItsVerse() = runTest {
        fake.listedNotes = listOf(
            NoteListing(1, range(1), "Nota uno", updatedAt = 10),
            NoteListing(2, range(2, 3), "Nota dos", updatedAt = 30)
        )
        fake.storedBookmarks = listOf(
            StoredBookmark(verseId(1), createdAt = 40),
            StoredBookmark(verseId(2), createdAt = 20)
        )

        val entries = list()(VERSION)

        assertEquals(
            listOf(
                AnnotationEntry(range(1), true, 1, Snippet.NoteText("Nota uno"), 40),
                AnnotationEntry(range(2, 3), false, 2, Snippet.NoteText("Nota dos"), 30),
                AnnotationEntry(range(2), true, null, Snippet.VerseText(TEXTS.getValue(2)), 20)
            ),
            entries
        )
    }

    @Test
    fun entriesOfTheSameTimeFollowTheVerseOrder() = runTest {
        fake.listedNotes = listOf(NoteListing(1, range(3), "Nota uno", updatedAt = 5))
        fake.storedBookmarks = listOf(
            StoredBookmark(verseId(2), createdAt = 5),
            StoredBookmark(verseId(1), createdAt = 5)
        )

        val entries = list()(VERSION)

        assertEquals(listOf(range(1), range(2), range(3)), entries.map { it.verses })
    }

    @Test
    fun aVerseTheVersionDoesNotHoldHasNoText() = runTest {
        fake.storedBookmarks = listOf(StoredBookmark(VerseId(2, 1, 1), createdAt = 1))

        assertEquals(Snippet.NotInVersion, list()(VERSION).single().snippet)
    }

    @Test
    fun bookmarkTextsAreReadInChunks() = runTest {
        val texts = (1..450).associateWith { "Palabras inventadas $it" }
        fake.storedBookmarks = texts.keys.map { StoredBookmark(VerseId(1, 1, it), 1) }
        val reading = reading(texts)

        val entries = list(reading)(VERSION)

        assertEquals(3, reading.calls)
        assertEquals(450, entries.count { it.snippet is Snippet.VerseText })
        assertEquals(ChapterRef(1, 1), entries.last().verses.ref)
    }
}
