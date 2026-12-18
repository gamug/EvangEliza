package io.github.gamug.evangeliza.domain.annotations

import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.RedactingLogger
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.Verse
import io.github.gamug.evangeliza.testing.FakeAnnotationRepositories
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.FakeVersion
import io.github.gamug.evangeliza.testing.RecordingLogSink
import io.github.gamug.evangeliza.testing.versionInfo
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HighlightsTest {
    private val sink = RecordingLogSink()
    private val fake = FakeAnnotationRepositories()
    private val reading = FakeReadingRepository(
        FakeVersion(
            versionInfo("rv_1909"),
            emptyList(),
            mapOf(REF to TEXTS.map { (verse, text) -> Verse(verseId(verse), text) })
        )
    )
    private val highlights =
        Highlights(fake.highlights, reading, AnnotationWrites(RedactingLogger(sink)) { 7L })
    private val valid = span(point(1, 0), point(1, 8))

    @Test
    fun applyWritesTheExactWords() = runTest {
        val result = highlights.apply(chapter(), listOf(valid), HighlightColor.GREEN)

        assertEquals(SaveResult.Saved(Unit), result)
        val insert = fake.appliedChanges.single().inserts.single()
        assertEquals(words(point(1, 0), point(1, 8)), insert.draft.exact)
        assertEquals(HighlightColor.GREEN, insert.draft.color)
        assertEquals(Stamps(7, 7), insert.stamps)
    }

    @Test
    fun applyPlansAgainstTheStoredHighlights() = runTest {
        fake.storedHighlights = listOf(highlight(5, point(1, 4), point(1, 12)))

        highlights.apply(chapter(), listOf(valid), HighlightColor.YELLOW)

        val changes = fake.appliedChanges.single()
        assertEquals(setOf(5L), changes.deleteIds)
        assertEquals(
            words(point(1, 0), point(1, 12)),
            changes.inserts.single().draft.exact
        )
    }

    @Test
    fun invalidSpansAreRejectedWithoutAnyCall() = runTest {
        val invalid = listOf(
            emptyList(),
            listOf(span(point(1, 0), point(1, 8), version = "rv_1909")),
            listOf(TextSpan("rvg_2004", ChapterRef(1, 2), point(1, 0), point(1, 8))),
            listOf(span(point(3, 0), point(4, 2))),
            listOf(span(point(1, 0), point(1, len(1) + 1))),
            listOf(span(point(1, len(1)), point(2, 0))),
            // One bad span rejects the valid ones too.
            listOf(valid, span(point(9, 0), point(9, 1)))
        )

        invalid.forEach { spans ->
            assertEquals(
                SaveResult.SaveFailed(ErrorCode.VALIDATION),
                highlights.apply(chapter(), spans, HighlightColor.BLUE)
            )
        }

        assertEquals(0, fake.calls)
    }

    @Test
    fun removeCutsAnotherVersionUsingItsTexts() = runTest {
        fake.storedHighlights = listOf(highlight(5, point(1, 4), point(2, 8), version = "rv_1909"))

        val result = highlights.remove(chapter(), listOf(valid))

        assertEquals(SaveResult.Saved(Unit), result)
        assertEquals(
            words(point(2, 0), point(2, 8), "rv_1909"),
            fake.appliedChanges.single().inserts.single().draft.exact
        )
    }

    @Test
    fun removeRejectsAnInvalidSelection() = runTest {
        val result = highlights.remove(chapter(), emptyList())

        assertEquals(SaveResult.SaveFailed(ErrorCode.VALIDATION), result)
        assertEquals(0, fake.calls)
    }

    @Test
    fun aFailedReadOfTheOtherVersionIsReturned() = runTest {
        fake.storedHighlights = listOf(highlight(5, point(1, 4), point(2, 8), version = "rv_1909"))
        reading.failWith = DomainException(ErrorCode.TIMEOUT, "injected")

        val result = highlights.remove(chapter(), listOf(valid))

        assertEquals(SaveResult.SaveFailed(ErrorCode.TIMEOUT), result)
        assertTrue(sink.entries.last().text.contains("operation=remove_highlight"))
        assertTrue(fake.appliedChanges.isEmpty())
    }

    @Test
    fun aFailureIsReturnedAndLoggedWithoutText() = runTest {
        val codes = listOf(ErrorCode.STORAGE_FULL, ErrorCode.STORAGE, ErrorCode.TIMEOUT)

        codes.forEach { code ->
            fake.failWith = DomainException(code, "injected")

            val result = highlights.apply(chapter(), listOf(valid), HighlightColor.BLUE)

            assertEquals(SaveResult.SaveFailed(code), result)
            val text = sink.entries.last().text
            assertTrue(text.contains("operation=apply_highlight"))
            assertTrue(text.contains("code=${code.name}"))
            assertTrue(text.contains("spans=1"))
            assertTrue(text.contains("verses=1"))
            assertTrue(text.contains("version=rvg_2004"))
            assertFalse(text.contains("Palabras"))
            assertFalse(text.contains(verseId(1).toString()))
        }
    }
}
