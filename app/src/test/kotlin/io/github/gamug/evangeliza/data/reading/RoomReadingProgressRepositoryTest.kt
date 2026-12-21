package io.github.gamug.evangeliza.data.reading

import androidx.room.useWriterConnection
import io.github.gamug.evangeliza.data.db.DatabaseFactory
import io.github.gamug.evangeliza.data.db.entities.ReadingHistoryEntity
import io.github.gamug.evangeliza.domain.DomainException
import io.github.gamug.evangeliza.domain.ErrorCode
import io.github.gamug.evangeliza.domain.reading.ChapterRef
import io.github.gamug.evangeliza.domain.reading.ReadingPlace
import io.github.gamug.evangeliza.domain.reading.ReadingVisit
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class RoomReadingProgressRepositoryTest {
    private val database = DatabaseFactory.inMemory(RuntimeEnvironment.getApplication())
    private val dao = database.readingProgressDao()
    private val repository = RoomReadingProgressRepository(database)

    @After
    fun closeDatabase() {
        database.close()
    }

    private fun visit(
        book: Int,
        chapter: Int,
        at: Long,
        verse: Int? = null,
        version: String = "a"
    ) = ReadingVisit(ReadingPlace(version, ChapterRef(book, chapter), verse), at)

    private fun record(visit: ReadingVisit, limit: Int = 100) =
        runBlocking { repository.record(visit, limit) }

    private fun positionRows(): Long = runBlocking {
        database.useWriterConnection { connection ->
            connection.usePrepared("SELECT COUNT(*) FROM reading_position") {
                it.step()
                it.getLong(0)
            }
        }
    }

    private fun history(limit: Int = 100) = runBlocking { repository.history(limit) }

    @Test
    fun withoutARecordThereIsNoPositionAndNoHistory() = runBlocking {
        assertNull(repository.lastPosition())
        assertEquals(emptyList<ReadingVisit>(), repository.history(100))
    }

    @Test
    fun thePositionKeepsOnlyTheLastRecordInOneRow() = runBlocking {
        record(visit(19, 23, at = 1, verse = 4))
        record(visit(1, 2, at = 2, version = "b"))

        assertEquals(ReadingPlace("b", ChapterRef(1, 2), null), repository.lastPosition())
        assertEquals(1L, positionRows())
    }

    @Test
    fun aVerseOtherThanOneRoundTripsAndVerseOneReadsBackAsTheWholeChapter() = runBlocking {
        record(visit(19, 23, at = 1, verse = 4))
        assertEquals(4, repository.lastPosition()?.verse)

        record(visit(19, 23, at = 2, verse = 1))
        assertNull(repository.lastPosition()?.verse)
    }

    @Test
    fun theHistoryIsNewestFirst() {
        record(visit(1, 1, at = 10))
        record(visit(2, 5, at = 30))
        record(visit(1, 3, at = 20))

        assertEquals(listOf(30L, 20L, 10L), history().map { it.visitedAt })
    }

    @Test
    fun aChapterKeepsOneEntryAcrossVersionsAndVerses() {
        record(visit(1, 1, at = 10, verse = 3, version = "a"))
        record(visit(1, 1, at = 20, verse = 7, version = "b"))

        assertEquals(listOf(visit(1, 1, at = 20, verse = 7, version = "b")), history())
    }

    @Test
    fun aChapterPrefixDoesNotMatchALongerChapterNumber() {
        record(visit(1, 10, at = 10))
        record(visit(1, 1, at = 20))
        record(visit(1, 1, at = 30))

        assertEquals(listOf(30L, 10L), history().map { it.visitedAt })
        assertEquals(listOf(1, 10), history().map { it.place.ref.chapter })
    }

    @Test
    fun aHundredAndOneRecordsKeepTheNewestHundred() {
        for (chapter in 1..101) record(visit(1, chapter, at = chapter.toLong()))

        val chapters = history().map { it.place.ref.chapter }

        assertEquals(100, chapters.size)
        assertEquals(101, chapters.first())
        assertEquals(2, chapters.last())
    }

    @Test
    fun theSameTimeIsOrderedByTheLaterRow() {
        record(visit(1, 1, at = 5))
        record(visit(1, 2, at = 5))

        assertEquals(listOf(2, 1), history().map { it.place.ref.chapter })
    }

    @Test
    fun historyHonoursItsLimit() {
        for (chapter in 1..5) record(visit(1, chapter, at = chapter.toLong()))

        assertEquals(listOf(5, 4), history(limit = 2).map { it.place.ref.chapter })
    }

    @Test
    fun anUndecodableHistoryRowIsSkipped() = runBlocking {
        record(visit(1, 1, at = 10))
        dao.insertVisit(ReadingHistoryEntity(0, "a", "not-a-verse", 99))

        assertEquals(listOf(10L), repository.history(100).map { it.visitedAt })
    }

    @Test
    fun anUndecodablePositionRowIsDamagedData() {
        runBlocking { dao.putPosition("a", "not-a-verse", 1) }

        val failure =
            assertThrows(DomainException::class.java) { runBlocking { repository.lastPosition() } }

        assertEquals(ErrorCode.DATA_DAMAGED, failure.code)
    }

    @Test
    fun aSqliteFailureIsADomainFailure() {
        runBlocking {
            database.useWriterConnection { connection ->
                connection.usePrepared("DROP TABLE reading_history") { it.step() }
            }
        }

        val failure = assertThrows(DomainException::class.java) { record(visit(1, 1, at = 1)) }

        assertEquals(ErrorCode.STORAGE, failure.code)
        // The transaction was rolled back, so the position was not saved either.
        assertNull(runBlocking { dao.position() })
    }
}
