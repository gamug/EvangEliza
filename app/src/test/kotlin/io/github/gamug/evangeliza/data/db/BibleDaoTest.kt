package io.github.gamug.evangeliza.data.db

import android.database.sqlite.SQLiteConstraintException
import androidx.room.immediateTransaction
import androidx.room.useWriterConnection
import io.github.gamug.evangeliza.data.db.entities.BibleBookEntity
import io.github.gamug.evangeliza.data.db.entities.BibleVersionEntity
import io.github.gamug.evangeliza.data.db.entities.VerseEntity
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class BibleDaoTest {
    private val database = DatabaseFactory.inMemory(RuntimeEnvironment.getApplication())
    private val dao = database.bibleDao()
    private val readingDao = database.readingDao()

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun readsBackWhatWasInserted() = runTest {
        dao.insertVersion(version("a"))
        dao.insertBooks(listOf(book("a", 2), book("a", 1)))
        dao.insertVerses(listOf(verse("a", 1)))

        assertEquals(listOf(VersionStateRow("a", 1)), dao.versionStates())
        assertEquals(listOf(book("a", 1), book("a", 2)), dao.books("a"))
        assertEquals(verse("a", 1), dao.verseById("a", "1-1-1"))
        assertNull(dao.verseById("a", "1-1-2"))
        assertEquals(1, dao.countVerses("a"))
    }

    @Test
    fun chapterComesBackInVerseOrder() = runTest {
        dao.insertVersion(version("a"))
        dao.insertVerses(listOf(verse("a", 3), verse("a", 1), verse("a", 2)))

        assertEquals(listOf(1, 2, 3), dao.chapter("a", 1, 1).map { it.verse })
    }

    @Test
    fun listsTheStoredVersions() = runTest {
        assertEquals(emptyList<VersionRow>(), readingDao.versions())

        dao.insertVersion(version("a"))

        assertEquals(listOf(VersionRow("a", "Versión de prueba", "full")), readingDao.versions())
    }

    @Test
    fun countsTheVersesOfOneChapterOfOneVersion() = runTest {
        for (code in listOf("a", "b")) dao.insertVersion(version(code))
        dao.insertVerses(listOf(verse("a", 1), verse("a", 2), verse("b", 1)))

        assertEquals(2, readingDao.countChapterVerses("a", 1, 1))
        assertEquals(0, readingDao.countChapterVerses("a", 1, 2))
        assertEquals(0, readingDao.countChapterVerses("a", 2, 1))
    }

    @Test
    fun deletingAVersionCascadesToItsBooksAndVersesOnly() = runTest {
        for (code in listOf("a", "b")) {
            dao.insertVersion(version(code))
            dao.insertBooks(listOf(book(code, 1)))
            dao.insertVerses(listOf(verse(code, 1)))
        }

        dao.deleteVersion("a")

        assertEquals(emptyList<BibleBookEntity>(), dao.books("a"))
        assertEquals(0, dao.countVerses("a"))
        assertEquals(listOf(book("b", 1)), dao.books("b"))
        assertEquals(1, dao.countVerses("b"))
    }

    @Test
    fun duplicatePrimaryKeyThrows() = runTest {
        dao.insertVersion(version("a"))
        dao.insertVerses(listOf(verse("a", 1)))

        assertThrows(SQLiteConstraintException::class.java) {
            runBlocking { dao.insertVerses(listOf(verse("a", 1))) }
        }
    }

    @Test
    fun deferredForeignKeyPassesWhenTheVersionRowIsInsertedLast() = runTest {
        database.useWriterConnection { connection ->
            connection.immediateTransaction {
                dao.insertVerses(listOf(verse("a", 1)))
                dao.insertVersion(version("a"))
            }
        }

        assertEquals(1, dao.countVerses("a"))
    }

    // A failed commit can leave the transaction open on that connection, so the row stays visible
    // there. TASK-051 must roll back explicitly. Reopening the file shows what was really saved.
    @Test
    fun deferredForeignKeyFailsAtCommitWithoutTheVersionRow() = runTest {
        val context = RuntimeEnvironment.getApplication()
        val fileDatabase = DatabaseFactory.build(context)

        assertThrows(SQLiteConstraintException::class.java) {
            runBlocking {
                fileDatabase.useWriterConnection { connection ->
                    connection.immediateTransaction {
                        fileDatabase.bibleDao().insertVerses(listOf(verse("a", 1)))
                    }
                }
            }
        }
        fileDatabase.close()

        val reopened = DatabaseFactory.build(context)
        try {
            assertEquals(0, reopened.bibleDao().countVerses("a"))
        } finally {
            reopened.close()
        }
    }

    private fun version(code: String) = BibleVersionEntity(
        code = code,
        name = "Versión de prueba",
        coverage = "full",
        licenseNote = "Licencia inventada",
        normalizationVersion = 1,
        verseCount = 1,
        sourceSha256 = "00",
        importedAt = 0L
    )

    private fun book(code: String, number: Int) =
        BibleBookEntity(code, number, "Libro de prueba", "old", chapterCount = 1)

    private fun verse(code: String, number: Int) = VerseEntity(
        versionCode = code,
        book = 1,
        chapter = 1,
        verse = number,
        verseId = "1-1-$number",
        text = "Frase inventada número $number",
        normalizedText = "frase inventada numero $number"
    )
}
