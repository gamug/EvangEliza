package io.github.gamug.evangeliza.domain.search

import io.github.gamug.evangeliza.core.reference.ParsedReference
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.LogLevel
import io.github.gamug.evangeliza.testing.FakeReadingRepository
import io.github.gamug.evangeliza.testing.RecordingAppLogger
import io.github.gamug.evangeliza.testing.bookInfo
import io.github.gamug.evangeliza.testing.fakeVersion
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val RVG = "rvg_2004"
private const val RV_1858 = "rv_1858"
private const val GENESIS = 1
private const val JOHN = 43
private const val JUDE = 65
private const val JOHN_CHAPTERS = 21
private const val VERSES = 30

class ResolveReferenceTest {
    private val logger = RecordingAppLogger()
    private val reading = FakeReadingRepository(
        fakeVersion(
            RVG,
            listOf(
                bookInfo(GENESIS, 50, "Génesis"),
                bookInfo(JOHN, JOHN_CHAPTERS, "Juan"),
                bookInfo(JUDE, 1, "Judas")
            ),
            VERSES
        ),
        fakeVersion(RV_1858, listOf(bookInfo(JOHN, JOHN_CHAPTERS, "Juan")), VERSES)
    )
    private val resolve = ResolveReference(reading, logger)

    private fun ref(
        book: Int,
        chapter: Int,
        verseStart: Int? = null,
        chapterEnd: Int? = null,
        verseEnd: Int? = null
    ) = ParsedReference(book, chapter, verseStart, chapterEnd, verseEnd)

    private fun passage(version: String, ref: ParsedReference) =
        ReferenceMatch.Passage(version, ref)

    @Test
    fun aValidReferenceIsAPassage() = runTest {
        assertEquals(passage(RVG, ref(JOHN, 3, 16)), resolve("Juan 3:16", RVG))
        assertEquals(passage(RVG, ref(JOHN, 3)), resolve("Juan 3", RVG))
        assertEquals(passage(RVG, ref(JOHN, 3, 16, null, 18)), resolve("Juan 3:16-18", RVG))
        assertEquals(passage(RVG, ref(JOHN, 3, 16, 4, 2)), resolve("Juan 3:16-4:2", RVG))
        assertEquals(passage(RVG, ref(JOHN, 3, null, 4, null)), resolve("Juan 3-4", RVG))
    }

    @Test
    fun theVersionNamesTheBooksToo() = runTest {
        assertEquals(passage(RV_1858, ref(JOHN, 3, 16)), resolve("Jn 3:16", RV_1858))
    }

    @Test
    fun aTextThatIsNotAReference() = runTest {
        assertEquals(ReferenceMatch.NotAReference, resolve("el amor de Dios", RVG))
        assertEquals(ReferenceMatch.NotAReference, resolve("Juan", RVG))
        assertEquals(ReferenceMatch.NotAReference, resolve("", RVG))
    }

    @Test
    fun aChapterBeyondTheBookIsOutOfRange() = runTest {
        val beyond = JOHN_CHAPTERS + 1

        assertEquals(ReferenceMatch.OutOfRange(JOHN, beyond), resolve("Juan $beyond", RVG))
        assertEquals(ReferenceMatch.OutOfRange(JOHN, beyond), resolve("Juan $beyond:1", RVG))
        assertEquals(ReferenceMatch.OutOfRange(JOHN, 3), resolve("Juan 3-$beyond", RVG))
    }

    @Test
    fun aVerseBeyondTheChapterIsOutOfRange() = runTest {
        val beyond = VERSES + 1

        assertEquals(ReferenceMatch.OutOfRange(JOHN, 3), resolve("Juan 3:$beyond", RVG))
        assertEquals(ReferenceMatch.OutOfRange(JOHN, 3), resolve("Juan 3:1-$beyond", RVG))
        assertEquals(ReferenceMatch.OutOfRange(JOHN, 3), resolve("Juan 3:16-4:$beyond", RVG))
        assertEquals(passage(RVG, ref(JOHN, 3, 1, null, VERSES)), resolve("Juan 3:1-$VERSES", RVG))
    }

    @Test
    fun anEndThatDoesNotComeAfterTheStartIsOutOfRange() = runTest {
        assertEquals(ReferenceMatch.OutOfRange(JOHN, 3), resolve("Juan 3:18-16", RVG))
        assertEquals(ReferenceMatch.OutOfRange(JOHN, 3), resolve("Juan 3:16-16", RVG))
        assertEquals(ReferenceMatch.OutOfRange(JOHN, 3), resolve("Juan 3:16-3:10", RVG))
        assertEquals(ReferenceMatch.OutOfRange(JOHN, 4), resolve("Juan 4-3", RVG))
        assertEquals(ReferenceMatch.OutOfRange(JOHN, 3), resolve("Juan 3:16-2:2", RVG))
        assertEquals(passage(RVG, ref(JOHN, 3, 16, 3, 18)), resolve("Juan 3:16-3:18", RVG))
    }

    @Test
    fun aBookTheVersionLacksIsNamedAsSuch() = runTest {
        assertEquals(ReferenceMatch.BookNotInVersion(GENESIS, 1), resolve("Génesis 1:1", RV_1858))
        assertEquals(ReferenceMatch.BookNotInVersion(GENESIS, 1), resolve("Gn 1", RV_1858))
    }

    @Test
    fun aLoneNumberInABookOfOneChapterIsAVerse() = runTest {
        assertEquals(passage(RVG, ref(JUDE, 1, 5)), resolve("Judas 5", RVG))
        assertEquals(passage(RVG, ref(JUDE, 1, 5, null, 8)), resolve("Judas 5-8", RVG))
        assertEquals(passage(RVG, ref(JUDE, 1)), resolve("Judas 1", RVG))
        assertEquals(passage(RVG, ref(JUDE, 1, 5)), resolve("Judas 1:5", RVG))
        assertEquals(ReferenceMatch.OutOfRange(JUDE, 1), resolve("Judas ${VERSES + 1}", RVG))
    }

    @Test
    fun aFailingRepositoryIsNotAReferenceAndIsLoggedWithoutTheText() = runTest {
        reading.failWith = DomainException(ErrorCode.STORAGE, "disk")

        assertEquals(ReferenceMatch.NotAReference, resolve("Juan 3:16", RVG))
        val call = logger.calls.single()
        assertEquals(LogLevel.WARN, call.level)
        assertTrue(call.fields.values.none { it.toString().contains("Juan") })
        assertTrue(!call.message.contains("Juan"))
    }

    @Test
    fun theBooksAreReadOncePerVersion() = runTest {
        resolve("Juan 3", RVG)
        val afterFirst = reading.calls

        resolve("Juan 4", RVG)
        resolve("el amor", RVG)

        assertEquals(1, afterFirst)
        assertEquals(afterFirst, reading.calls)
    }
}
